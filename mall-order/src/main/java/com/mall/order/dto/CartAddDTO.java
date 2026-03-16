package com.mall.order.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 购物车添加请求
 */
@Data
@Schema(description = "购物车添加请求")
public class CartAddDTO {

    @NotNull(message = "商品ID不能为空")
    @Schema(description = "商品ID")
    private Long productId;

    @NotNull(message = "数量不能为空")
    @Min(value = 1, message = "数量最少为1")
    @Schema(description = "数量")
    private Integer quantity;
}
