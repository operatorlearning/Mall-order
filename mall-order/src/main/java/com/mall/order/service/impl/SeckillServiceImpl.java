package com.mall.order.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mall.order.common.Constants;
import com.mall.order.common.ResultCode;
import com.mall.order.config.RabbitMQConfig;
import com.mall.order.dto.SeckillRequestDTO;
import com.mall.order.entity.*;
import com.mall.order.enums.OrderStatus;
import com.mall.order.exception.BusinessException;
import com.mall.order.mapper.*;
import com.mall.order.service.SeckillService;
import com.mall.order.service.StockService;
import com.mall.order.util.RedisUtil;
import com.mall.order.util.SnowflakeIdGenerator;
import com.mall.order.util.UserContext;
import com.mall.order.vo.SeckillActivityVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * 秒杀服务实现
 *
 * 秒杀核心流程:
 * 1. 校验活动状态和时间窗口
 * 2. 接口限流 (滑动窗口)
 * 3. 重复秒杀校验 (Redis标记)
 * 4. Redis预减库存 (Lua脚本原子操作)
 * 5. Redisson分布式锁 (防止并发问题)
 * 6. 数据库扣减库存 (乐观锁兜底)
 * 7. 创建秒杀订单
 * 8. 发送延迟关单消息
 *
 * 防超卖核心:
 * - 第一层: Redis Lua脚本原子预减
 * - 第二层: Redisson分布式锁串行化
 * - 第三层: 数据库乐观锁 (version)
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SeckillServiceImpl implements SeckillService {

    private final SeckillActivityMapper seckillMapper;
    private final ProductMapper productMapper;
    private final OrderMapper orderMapper;
    private final OrderItemMapper orderItemMapper;
    private final RedisUtil redisUtil;
    private final RedissonClient redissonClient;
    private final RabbitTemplate rabbitTemplate;
    private final DefaultRedisScript<Long> stockDecrScript;
    private final DefaultRedisScript<Long> rateLimitScript;

    @Override
    public List<SeckillActivityVO> listActivities() {
        List<SeckillActivity> activities = seckillMapper.selectList(
                new LambdaQueryWrapper<SeckillActivity>()
                        .eq(SeckillActivity::getDeleted, 0)
                        .le(SeckillActivity::getStartTime, LocalDateTime.now())
                        .ge(SeckillActivity::getEndTime, LocalDateTime.now())
                        .orderByAsc(SeckillActivity::getStartTime));

        return activities.stream()
                .map(this::convertToVO)
                .collect(Collectors.toList());
    }

    @Override
    public SeckillActivityVO getActivityDetail(Long activityId) {
        SeckillActivity activity = seckillMapper.selectById(activityId);
        if (activity == null) {
            throw new BusinessException("秒杀活动不存在");
        }
        return convertToVO(activity);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public String doSeckill(SeckillRequestDTO dto) {
        Long userId = UserContext.getCurrentUserId();
        if (userId == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED);
        }

        Long activityId = dto.getActivityId();

        // 1. 校验活动
        SeckillActivity activity = seckillMapper.selectById(activityId);
        if (activity == null) {
            throw new BusinessException("秒杀活动不存在");
        }

        LocalDateTime now = LocalDateTime.now();
        if (now.isBefore(activity.getStartTime())) {
            throw new BusinessException(ResultCode.SECKILL_NOT_START);
        }
        if (now.isAfter(activity.getEndTime())) {
            throw new BusinessException(ResultCode.SECKILL_ENDED);
        }

        // 2. 接口限流 (每个用户每秒最多10次请求)
        String rateLimitKey = Constants.REDIS_RATE_LIMIT + "seckill:" + userId;
        Long allowed = redisUtil.getRedisTemplate().execute(
                rateLimitScript,
                Collections.singletonList(rateLimitKey),
                10, 1  // 每秒10次
        );
        if (allowed == null || allowed == 0) {
            throw new BusinessException(ResultCode.SECKILL_LIMIT);
        }

        // 3. 重复秒杀校验
        String orderKey = Constants.REDIS_SECKILL_ORDER + activityId + ":" + userId;
        Boolean absent = redisUtil.setIfAbsent(orderKey, "1", 24, TimeUnit.HOURS);
        if (absent == null || !absent) {
            throw new BusinessException(ResultCode.SECKILL_REPEATED);
        }

        // 4. Redis预减库存 (Lua脚本)
        String stockKey = Constants.REDIS_SECKILL_STOCK + activityId;
        Long result = redisUtil.getRedisTemplate().execute(
                stockDecrScript,
                Collections.singletonList(stockKey),
                1
        );
        if (result == null || result <= 0) {
            // 库存不足, 清除秒杀标记
            redisUtil.delete(orderKey);
            throw new BusinessException(ResultCode.SECKILL_SOLD_OUT);
        }

        // 5. 分布式锁 (Redisson)
        String lockKey = Constants.REDIS_LOCK + "seckill:" + activityId;
        RLock lock = redissonClient.getLock(lockKey);

        try {
            boolean locked = lock.tryLock(5, 10, TimeUnit.SECONDS);
            if (!locked) {
                redisUtil.delete(orderKey);
                redisUtil.increment(stockKey);
                throw new BusinessException(ResultCode.DISTRIBUTED_LOCK_FAIL);
            }

            // 6. 数据库乐观锁扣减
            int rows = seckillMapper.deductStock(activityId);
            if (rows <= 0) {
                redisUtil.delete(orderKey);
                redisUtil.increment(stockKey);
                throw new BusinessException(ResultCode.SECKILL_SOLD_OUT);
            }

            // 7. 创建秒杀订单
            Product product = productMapper.selectById(activity.getProductId());
            String orderNo = SnowflakeIdGenerator.generateOrderNo();

            Order order = new Order();
            order.setOrderNo(orderNo);
            order.setUserId(userId);
            order.setTotalAmount(activity.getSeckillPrice());
            order.setPayAmount(activity.getSeckillPrice());
            order.setFreight(BigDecimal.ZERO);
            order.setStatus(OrderStatus.UNPAID);
            order.setAddress(dto.getAddress());
            order.setReceiver(dto.getReceiver());
            order.setReceiverPhone(dto.getReceiverPhone());
            order.setSeckill(true);
            order.setSeckillId(activityId);
            orderMapper.insert(order);

            // 订单项
            OrderItem orderItem = new OrderItem();
            orderItem.setOrderId(order.getId());
            orderItem.setOrderNo(orderNo);
            orderItem.setProductId(product.getId());
            orderItem.setProductName(product.getName());
            orderItem.setProductImage(product.getMainImage());
            orderItem.setPrice(activity.getSeckillPrice());
            orderItem.setQuantity(1);
            orderItem.setSubtotal(activity.getSeckillPrice());
            orderItemMapper.insert(orderItem);

            // 8. 发送延迟关单消息
            rabbitTemplate.convertAndSend(
                    RabbitMQConfig.ORDER_EXCHANGE,
                    RabbitMQConfig.ORDER_DELAY_KEY,
                    orderNo
            );

            log.info("秒杀成功! activityId={}, userId={}, orderNo={}", activityId, userId, orderNo);
            return orderNo;

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            redisUtil.delete(orderKey);
            redisUtil.increment(stockKey);
            throw new BusinessException("秒杀失败, 请重试");
        } finally {
            if (lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
    }

    @Override
    public void warmUp(Long activityId) {
        SeckillActivity activity = seckillMapper.selectById(activityId);
        if (activity == null) return;

        // 预热秒杀库存到Redis
        String stockKey = Constants.REDIS_SECKILL_STOCK + activityId;
        redisUtil.set(stockKey, activity.getStockCount(), 24, TimeUnit.HOURS);

        log.info("秒杀库存预热完成, activityId={}, stock={}", activityId, activity.getStockCount());
    }

    private SeckillActivityVO convertToVO(SeckillActivity activity) {
        SeckillActivityVO vo = new SeckillActivityVO();
        vo.setId(activity.getId());
        vo.setName(activity.getName());
        vo.setProductId(activity.getProductId());
        vo.setSeckillPrice(activity.getSeckillPrice());
        vo.setOriginalPrice(activity.getOriginalPrice());
        vo.setRemainStock(activity.getStockCount() - activity.getSoldCount());
        vo.setLimitCount(activity.getLimitCount());
        vo.setStartTime(activity.getStartTime());
        vo.setEndTime(activity.getEndTime());

        // 查商品信息
        Product product = productMapper.selectById(activity.getProductId());
        if (product != null) {
            vo.setProductName(product.getName());
            vo.setProductImage(product.getMainImage());
        }

        // 活动状态
        LocalDateTime now = LocalDateTime.now();
        if (now.isBefore(activity.getStartTime())) {
            vo.setStatus(0);
            vo.setStatusDesc("未开始");
        } else if (now.isAfter(activity.getEndTime())) {
            vo.setStatus(2);
            vo.setStatusDesc("已结束");
        } else {
            vo.setStatus(1);
            vo.setStatusDesc("进行中");
        }

        return vo;
    }
}
