package com.mall.order.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mall.order.common.Constants;
import com.mall.order.common.PageResult;
import com.mall.order.common.ResultCode;
import com.mall.order.config.RabbitMQConfig;
import com.mall.order.dto.OrderCreateDTO;
import com.mall.order.dto.OrderItemDTO;
import com.mall.order.entity.Order;
import com.mall.order.entity.OrderItem;
import com.mall.order.entity.Product;
import com.mall.order.enums.OrderStatus;
import com.mall.order.exception.BusinessException;
import com.mall.order.mapper.OrderItemMapper;
import com.mall.order.mapper.OrderMapper;
import com.mall.order.mapper.ProductMapper;
import com.mall.order.service.OrderService;
import com.mall.order.service.StockService;
import com.mall.order.util.RedisUtil;
import com.mall.order.util.SnowflakeIdGenerator;
import com.mall.order.util.UserContext;
import com.mall.order.vo.OrderVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * 订单服务实现
 *
 * 下单核心流程:
 * 1. 幂等性校验 (基于Token)
 * 2. 验证商品状态、库存
 * 3. Redis预减库存 (Lua脚本, 原子操作防超卖)
 * 4. 计算价格
 * 5. 生成订单号 (雪花算法)
 * 6. 创建订单 + 订单项 (事务)
 * 7. 数据库乐观锁扣减库存
 * 8. 发送延迟消息到MQ (超时30分钟自动关单)
 *
 * 取消订单:
 * 1. 校验订单状态
 * 2. 更新状态为已取消
 * 3. Redis + DB 回滚库存
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    private final OrderMapper orderMapper;
    private final OrderItemMapper orderItemMapper;
    private final ProductMapper productMapper;
    private final StockService stockService;
    private final RedisUtil redisUtil;
    private final RabbitTemplate rabbitTemplate;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public String createOrder(OrderCreateDTO dto) {
        Long userId = UserContext.getCurrentUserId();
        if (userId == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED);
        }

        // 1. 幂等性校验
        checkIdempotent(dto.getIdempotentToken());

        // 2. 验证商品并计算价格
        List<OrderItemDTO> items = dto.getItems();
        BigDecimal totalAmount = BigDecimal.ZERO;
        List<OrderItem> orderItems = new ArrayList<>();
        // 记录需要回滚的库存 (如果后续步骤失败)
        Map<Long, Integer> deductedStocks = new LinkedHashMap<>();

        try {
            for (OrderItemDTO item : items) {
                Product product = productMapper.selectById(item.getProductId());
                if (product == null || product.getStatus() != 1) {
                    throw new BusinessException(ResultCode.PRODUCT_NOT_FOUND);
                }

                // 3. Redis预减库存
                boolean deducted = stockService.deductStockInRedis(
                        item.getProductId(), item.getQuantity());
                if (!deducted) {
                    throw new BusinessException(ResultCode.STOCK_NOT_ENOUGH,
                            "商品[" + product.getName() + "]库存不足");
                }
                deductedStocks.put(item.getProductId(), item.getQuantity());

                // 计算小计
                BigDecimal subtotal = product.getPrice()
                        .multiply(new BigDecimal(item.getQuantity()));
                totalAmount = totalAmount.add(subtotal);

                // 构建订单项
                OrderItem orderItem = new OrderItem();
                orderItem.setProductId(product.getId());
                orderItem.setProductName(product.getName());
                orderItem.setProductImage(product.getMainImage());
                orderItem.setPrice(product.getPrice());
                orderItem.setQuantity(item.getQuantity());
                orderItem.setSubtotal(subtotal);
                orderItems.add(orderItem);
            }

            // 4. 生成订单号
            String orderNo = SnowflakeIdGenerator.generateOrderNo();

            // 5. 创建订单
            Order order = new Order();
            order.setOrderNo(orderNo);
            order.setUserId(userId);
            order.setTotalAmount(totalAmount);
            order.setPayAmount(totalAmount); // 暂无优惠
            order.setFreight(BigDecimal.ZERO);
            order.setStatus(OrderStatus.UNPAID);
            order.setAddress(dto.getAddress());
            order.setReceiver(dto.getReceiver());
            order.setReceiverPhone(dto.getReceiverPhone());
            order.setRemark(dto.getRemark());
            order.setSeckill(false);
            orderMapper.insert(order);

            // 6. 创建订单项
            for (OrderItem orderItem : orderItems) {
                orderItem.setOrderId(order.getId());
                orderItem.setOrderNo(orderNo);
                orderItemMapper.insert(orderItem);
            }

            // 7. 数据库乐观锁扣减库存
            for (OrderItemDTO item : items) {
                boolean dbDeducted = stockService.deductStockInDB(
                        item.getProductId(), item.getQuantity());
                if (!dbDeducted) {
                    // DB扣减失败, 抛异常触发事务回滚
                    throw new BusinessException(ResultCode.STOCK_DEDUCT_FAIL);
                }
            }

            // 8. 发送延迟消息 - 超时30分钟自动关单
            rabbitTemplate.convertAndSend(
                    RabbitMQConfig.ORDER_EXCHANGE,
                    RabbitMQConfig.ORDER_DELAY_KEY,
                    orderNo
            );

            log.info("订单创建成功, orderNo={}, userId={}, amount={}",
                    orderNo, userId, totalAmount);
            return orderNo;

        } catch (Exception e) {
            // 回滚Redis库存（捕获所有异常，防止库存泄漏）
            deductedStocks.forEach(stockService::rollbackStockInRedis);
            throw e;
        }
    }

    @Override
    public OrderVO getOrderDetail(String orderNo) {
        Long userId = UserContext.getCurrentUserId();
        Order order = orderMapper.selectOne(
                new LambdaQueryWrapper<Order>()
                        .eq(Order::getOrderNo, orderNo)
                        .eq(Order::getUserId, userId));

        if (order == null) {
            throw new BusinessException(ResultCode.ORDER_NOT_FOUND);
        }

        return convertToVO(order);
    }

    @Override
    public PageResult<OrderVO> listMyOrders(Integer pageNum, Integer pageSize, Integer status) {
        Long userId = UserContext.getCurrentUserId();
        pageNum = pageNum == null ? Constants.DEFAULT_PAGE_NUM : pageNum;
        pageSize = pageSize == null ? Constants.DEFAULT_PAGE_SIZE : pageSize;

        LambdaQueryWrapper<Order> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Order::getUserId, userId);
        if (status != null) {
            wrapper.eq(Order::getStatus, OrderStatus.of(status));
        }
        wrapper.orderByDesc(Order::getCreateTime);

        Page<Order> page = orderMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
        List<OrderVO> voList = page.getRecords().stream()
                .map(this::convertToVO)
                .collect(Collectors.toList());

        return PageResult.of(voList, page.getTotal(), pageNum, pageSize);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancelOrder(String orderNo) {
        Long userId = UserContext.getCurrentUserId();
        Order order = orderMapper.selectOne(
                new LambdaQueryWrapper<Order>()
                        .eq(Order::getOrderNo, orderNo)
                        .eq(Order::getUserId, userId));

        if (order == null) {
            throw new BusinessException(ResultCode.ORDER_NOT_FOUND);
        }
        if (order.getStatus() != OrderStatus.UNPAID) {
            throw new BusinessException(ResultCode.ORDER_STATUS_ERROR,
                    "只有待支付订单可以取消");
        }

        // 更新订单状态
        order.setStatus(OrderStatus.CANCELLED);
        orderMapper.updateById(order);

        // 回滚库存
        rollbackOrderStock(orderNo);

        log.info("订单取消成功, orderNo={}", orderNo);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void autoCancelOrder(String orderNo) {
        Order order = orderMapper.selectOne(
                new LambdaQueryWrapper<Order>()
                        .eq(Order::getOrderNo, orderNo));

        if (order == null) {
            return;
        }

        // 只取消待支付的订单
        if (order.getStatus() != OrderStatus.UNPAID) {
            log.info("订单已处理, 跳过自动取消, orderNo={}, status={}", orderNo, order.getStatus());
            return;
        }

        // 更新状态
        order.setStatus(OrderStatus.CANCELLED);
        orderMapper.updateById(order);

        // 回滚库存
        rollbackOrderStock(orderNo);

        log.info("订单超时自动取消, orderNo={}", orderNo);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void confirmReceive(String orderNo) {
        Long userId = UserContext.getCurrentUserId();
        Order order = orderMapper.selectOne(
                new LambdaQueryWrapper<Order>()
                        .eq(Order::getOrderNo, orderNo)
                        .eq(Order::getUserId, userId));

        if (order == null) {
            throw new BusinessException(ResultCode.ORDER_NOT_FOUND);
        }
        if (order.getStatus() != OrderStatus.SHIPPED) {
            throw new BusinessException(ResultCode.ORDER_STATUS_ERROR,
                    "只有已发货订单可以确认收货");
        }

        order.setStatus(OrderStatus.COMPLETED);
        orderMapper.updateById(order);

        log.info("确认收货成功, orderNo={}", orderNo);
    }

    @Override
    public String getIdempotentToken() {
        String token = UUID.randomUUID().toString().replace("-", "");
        redisUtil.set(Constants.REDIS_IDEMPOTENT + token, "1",
                30, TimeUnit.MINUTES);
        return token;
    }

    // ==================== 私有方法 ====================

    /**
     * 幂等性校验
     */
    private void checkIdempotent(String idempotentToken) {
        if (!StringUtils.hasText(idempotentToken)) {
            return; // 不强制要求幂等Token
        }
        String key = Constants.REDIS_IDEMPOTENT + idempotentToken;
        Boolean deleted = redisUtil.delete(key);
        if (deleted == null || !deleted) {
            throw new BusinessException(ResultCode.IDEMPOTENT_ERROR);
        }
    }

    /**
     * 回滚订单相关库存
     */
    private void rollbackOrderStock(String orderNo) {
        List<OrderItem> items = orderItemMapper.selectList(
                new LambdaQueryWrapper<OrderItem>()
                        .eq(OrderItem::getOrderNo, orderNo));

        for (OrderItem item : items) {
            stockService.rollbackStockInRedis(item.getProductId(), item.getQuantity());
            stockService.rollbackStockInDB(item.getProductId(), item.getQuantity());
        }

        // 发送库存回滚消息
        rabbitTemplate.convertAndSend(
                RabbitMQConfig.ORDER_EXCHANGE,
                RabbitMQConfig.STOCK_ROLLBACK_KEY,
                orderNo
        );
    }

    /**
     * Order -> OrderVO
     */
    private OrderVO convertToVO(Order order) {
        OrderVO vo = new OrderVO();
        vo.setId(order.getId());
        vo.setOrderNo(order.getOrderNo());
        vo.setUserId(order.getUserId());
        vo.setTotalAmount(order.getTotalAmount());
        vo.setPayAmount(order.getPayAmount());
        vo.setFreight(order.getFreight());
        vo.setStatus(order.getStatus().getDesc());
        vo.setStatusCode(order.getStatus().getCode());
        if (order.getPayType() != null && order.getPayType() >= 1 && order.getPayType() <= com.mall.order.enums.PaymentType.values().length) {
            vo.setPayType(com.mall.order.enums.PaymentType.values()[order.getPayType() - 1].getDesc());
        }
        vo.setPayTime(order.getPayTime());
        vo.setAddress(order.getAddress());
        vo.setReceiver(order.getReceiver());
        vo.setReceiverPhone(order.getReceiverPhone());
        vo.setRemark(order.getRemark());
        vo.setSeckill(order.getSeckill());
        vo.setCreateTime(order.getCreateTime());

        // 查询订单项
        List<OrderItem> items = orderItemMapper.selectList(
                new LambdaQueryWrapper<OrderItem>()
                        .eq(OrderItem::getOrderNo, order.getOrderNo()));

        List<OrderVO.OrderItemVO> itemVOs = items.stream().map(item -> {
            OrderVO.OrderItemVO itemVO = new OrderVO.OrderItemVO();
            itemVO.setProductId(item.getProductId());
            itemVO.setProductName(item.getProductName());
            itemVO.setProductImage(item.getProductImage());
            itemVO.setPrice(item.getPrice());
            itemVO.setQuantity(item.getQuantity());
            itemVO.setSubtotal(item.getSubtotal());
            return itemVO;
        }).collect(Collectors.toList());

        vo.setItems(itemVOs);
        return vo;
    }
}
