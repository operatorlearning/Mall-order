package com.mall.order.service;

/**
 * 库存服务接口
 * 负责Redis库存预减 + 数据库库存扣减
 */
public interface StockService {

    /**
     * Redis预减库存 (Lua脚本原子操作)
     *
     * @param productId 商品ID
     * @param quantity  扣减数量
     * @return true-成功, false-库存不足
     */
    boolean deductStockInRedis(Long productId, int quantity);

    /**
     * Redis回滚库存
     */
    void rollbackStockInRedis(Long productId, int quantity);

    /**
     * 数据库扣减库存 (乐观锁)
     *
     * @return true-成功, false-失败
     */
    boolean deductStockInDB(Long productId, int quantity);

    /**
     * 数据库回滚库存
     */
    void rollbackStockInDB(Long productId, int quantity);

    /**
     * 将商品库存预热到Redis
     */
    void warmUpStock(Long productId, int stock);

    /**
     * 获取Redis中的库存
     */
    Integer getStockFromRedis(Long productId);
}
