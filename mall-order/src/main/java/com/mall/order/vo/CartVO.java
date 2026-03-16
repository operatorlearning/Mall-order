package com.mall.order.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

/**
 * 购物车视图
 */
@Data
@Schema(description = "购物车信息")
public class CartVO {

    @Schema(description = "购物车商品列表")
    private List<CartItemVO> items;

    @Schema(description = "商品总数")
    private Integer totalCount;

    @Schema(description = "总金额")
    private BigDecimal totalAmount;

    /**
     * 购物车项视图
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "购物车商品项")
    public static class CartItemVO {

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

        @Schema(description = "库存是否充足")
        private Boolean stockEnough;
    }
}
