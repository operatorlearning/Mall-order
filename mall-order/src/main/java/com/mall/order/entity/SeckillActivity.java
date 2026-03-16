package com.mall.order.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 秒杀活动实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_seckill_activity")
public class SeckillActivity extends BaseEntity {

    /** 活动名称 */
    private String name;

    /** 商品ID */
    private Long productId;

    /** 秒杀价格(元) */
    private BigDecimal seckillPrice;

    /** 原价(元) */
    private BigDecimal originalPrice;

    /** 秒杀库存 */
    private Integer stockCount;

    /** 已售数量 */
    private Integer soldCount;

    /** 每人限购数量 */
    private Integer limitCount;

    /** 开始时间 */
    private LocalDateTime startTime;

    /** 结束时间 */
    private LocalDateTime endTime;

    /** 状态: 0-未开始 1-进行中 2-已结束 */
    private Integer status;

    /** 乐观锁 */
    @Version
    private Integer version;
}
