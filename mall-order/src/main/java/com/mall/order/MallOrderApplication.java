package com.mall.order;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * MallOrder - 高并发电商订单系统
 * <p>
 * 核心功能:
 * 1. 用户认证与授权 (JWT双Token + Spring Security)
 * 2. 商品管理与库存控制 (乐观锁 + Redis预减库存)
 * 3. 购物车 (Redis实现)
 * 4. 订单管理 (异步下单 + 超时自动关单)
 * 5. 秒杀抢购 (Redis + 分布式锁 + 限流)
 * 6. 支付模拟 (状态机 + 回调)
 *
 * @author mall
 * @since 2024
 */
@SpringBootApplication
@MapperScan("com.mall.order.mapper")
@EnableAsync
@EnableScheduling
public class MallOrderApplication {

    public static void main(String[] args) {
        SpringApplication.run(MallOrderApplication.class, args);
    }
}
