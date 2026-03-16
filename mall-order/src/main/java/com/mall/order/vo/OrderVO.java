package com.mall.order.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 订单详情视图
 */
@Data
@Schema(description = "订单详情")
public class OrderVO {

    @Schema(description = "订单ID")
    private Long id;

    @Schema(description = "订单号")
    private String orderNo;

    @Schema(description = "用户ID")
    private Long userId;

    @Schema(description = "总金额")
    private BigDecimal totalAmount;

    @Schema(description = "实付金额")
    private BigDecimal payAmount;

    @Schema(description = "运费")
    private BigDecimal freight;

    @Schema(description = "订单状态")
    private String status;

    @Schema(description = "状态码")
    private Integer statusCode;

    @Schema(description = "支付方式")
    private String payType;

    @Schema(description = "支付时间")
    private LocalDateTime payTime;

    @Schema(description = "收货地址")
    private String address;

    @Schema(description = "收货人")
    private String receiver;

    @Schema(description = "收货人电话")
    private String receiverPhone;

    @Schema(description = "备注")
    private String remark;

    @Schema(description = "是否秒杀订单")
    private Boolean seckill;

    @Schema(description = "订单项列表")
    private List<OrderItemVO> items;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    /**
     * 订单项视图
     */
    @Data
    @Schema(description = "订单项")
    public static class OrderItemVO {

        @Schema(description = "商品ID")
        private Long productId;

        @Schema(description = "商品名称")
        private String productName;

        @Schema(description = "商品图片")
        private String productImage;

        @Schema(description = "单价")
        private BigDecimal price;

        @Schema(description = "数量")
        private Integer quantity;

        @Schema(description = "小计")
        private BigDecimal subtotal;
    }
}
