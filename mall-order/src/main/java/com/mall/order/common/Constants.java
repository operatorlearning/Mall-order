package com.mall.order.common;

/**
 * 系统常量
 */
public interface Constants {

    // ==================== Redis Key前缀 ====================
    /** 用户Token缓存 */
    String REDIS_USER_TOKEN = "user:token:";
    /** 用户信息缓存 */
    String REDIS_USER_INFO = "user:info:";
    /** 商品详情缓存 */
    String REDIS_PRODUCT_DETAIL = "product:detail:";
    /** 商品库存缓存 */
    String REDIS_PRODUCT_STOCK = "product:stock:";
    /** 购物车 */
    String REDIS_CART = "cart:";
    /** 秒杀库存 */
    String REDIS_SECKILL_STOCK = "seckill:stock:";
    /** 秒杀订单标记 (防止重复秒杀) */
    String REDIS_SECKILL_ORDER = "seckill:order:";
    /** 接口限流 */
    String REDIS_RATE_LIMIT = "rate:limit:";
    /** 幂等性校验 */
    String REDIS_IDEMPOTENT = "idempotent:";
    /** 分布式锁 */
    String REDIS_LOCK = "lock:";

    // ==================== 用户角色 ====================
    String ROLE_ADMIN = "ADMIN";
    String ROLE_USER = "USER";

    // ==================== 默认分页参数 ====================
    int DEFAULT_PAGE_NUM = 1;
    int DEFAULT_PAGE_SIZE = 10;
    int MAX_PAGE_SIZE = 100;
}
