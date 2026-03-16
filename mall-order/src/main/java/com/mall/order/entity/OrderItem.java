package com.mall.order.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/**
 * 订单项实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_order_item")
public class OrderItem extends BaseEntity {

    /** 订单ID */
    private Long orderId;

    /** 订单号 */
    private String orderNo;

    /** 商品ID */
    private Long productId;

    /** 商品名称 (冗余) */
    private String productName;

    /** 商品图片 (冗余) */
    private String productImage;

    /** 商品单价(元) */
    private BigDecimal price;

    /** 购买数量 */
    private Integer quantity;

    /** 小计金额(元) */
    private BigDecimal subtotal;
}
