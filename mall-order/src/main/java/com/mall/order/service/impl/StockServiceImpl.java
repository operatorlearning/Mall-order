package com.mall.order.service.impl;

import com.mall.order.common.Constants;
import com.mall.order.mapper.ProductMapper;
import com.mall.order.service.StockService;
import com.mall.order.util.RedisUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.concurrent.TimeUnit;

/**
 * 库存服务实现
 * 核心: Redis预减库存(Lua脚本) + 数据库乐观锁扣减
 * 
 * 扣减流程: Redis预减 -> MQ异步 -> DB乐观锁扣减
 * 回滚流程: Redis归还 + DB归还
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class StockServiceImpl implements StockService {

    private final RedisUtil redisUtil;
    private final ProductMapper productMapper;
    private final DefaultRedisScript<Long> stockDecrScript;

    @Override
    public boolean deductStockInRedis(Long productId, int quantity) {
        String key = Constants.REDIS_PRODUCT_STOCK + productId;

        // 使用Lua脚本原子性扣减, 防止超卖
        Long result = redisUtil.getRedisTemplate().execute(
                stockDecrScript,
                Collections.singletonList(key),
                quantity
        );

        if (result == null || result == -1) {
            log.warn("Redis中未找到商品库存, productId={}", productId);
            return false;
        }
        if (result == 0) {
            log.warn("Redis库存不足, productId={}, 请求数量={}", productId, quantity);
            return false;
        }

        log.info("Redis预减库存成功, productId={}, 扣减数量={}", productId, quantity);
        return true;
    }

    @Override
    public void rollbackStockInRedis(Long productId, int quantity) {
        String key = Constants.REDIS_PRODUCT_STOCK + productId;
        redisUtil.increment(key, quantity);
        log.info("Redis库存回滚, productId={}, 回滚数量={}", productId, quantity);
    }

    @Override
    public boolean deductStockInDB(Long productId, int quantity) {
        int rows = productMapper.deductStock(productId, quantity);
        if (rows > 0) {
            log.info("DB库存扣减成功, productId={}, 扣减数量={}", productId, quantity);
            return true;
        }
        log.warn("DB库存扣减失败(乐观锁冲突), productId={}, 扣减数量={}", productId, quantity);
        return false;
    }

    @Override
    public void rollbackStockInDB(Long productId, int quantity) {
        productMapper.rollbackStock(productId, quantity);
        log.info("DB库存回滚, productId={}, 回滚数量={}", productId, quantity);
    }

    @Override
    public void warmUpStock(Long productId, int stock) {
        String key = Constants.REDIS_PRODUCT_STOCK + productId;
        redisUtil.set(key, stock, 24, TimeUnit.HOURS);
        log.info("库存预热完成, productId={}, stock={}", productId, stock);
    }

    @Override
    public Integer getStockFromRedis(Long productId) {
        String key = Constants.REDIS_PRODUCT_STOCK + productId;
        Object value = redisUtil.get(key);
        return value != null ? Integer.parseInt(value.toString()) : null;
    }
}
