package com.mall.order.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.mall.order.enums.PaymentStatus;
import com.mall.order.enums.PaymentType;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 支付记录实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_payment_record")
public class PaymentRecord extends BaseEntity {

    /** 支付流水号 */
    private String paymentNo;

    /** 订单号 */
    private String orderNo;

    /** 用户ID */
    private Long userId;

    /** 支付金额(元) */
    private BigDecimal amount;

    /** 支付方式 */
    private PaymentType payType;

    /** 支付状态 */
    private PaymentStatus status;

    /** 第三方支付流水号 */
    private String tradeNo;

    /** 支付时间 */
    private LocalDateTime payTime;

    /** 回调时间 */
    private LocalDateTime callbackTime;

    /** 回调内容 */
    private String callbackContent;
}
