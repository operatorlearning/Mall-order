package com.mall.order.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.mall.order.enums.OrderStatus;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 订单实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_order")
public class Order extends BaseEntity {

    /** 订单号 (雪花算法生成) */
    private String orderNo;

    /** 用户ID */
    private Long userId;

    /** 订单总金额(元) */
    private BigDecimal totalAmount;

    /** 实付金额(元) */
    private BigDecimal payAmount;

    /** 运费(元) */
    private BigDecimal freight;

    /** 订单状态 */
    private OrderStatus status;

    /** 支付方式: 1-支付宝 2-微信 3-余额 */
    private Integer payType;

    /** 支付时间 */
    private LocalDateTime payTime;

    /** 发货时间 */
    private LocalDateTime shipTime;

    /** 收货时间 */
    private LocalDateTime receiveTime;

    /** 收货地址 */
    private String address;

    /** 收货人 */
    private String receiver;

    /** 收货人电话 */
    private String receiverPhone;

    /** 订单备注 */
    private String remark;

    /** 是否为秒杀订单 */
    private Boolean seckill;

    /** 秒杀活动ID */
    private Long seckillId;
}
