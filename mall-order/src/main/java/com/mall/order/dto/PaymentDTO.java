package com.mall.order.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 支付请求
 */
@Data
@Schema(description = "支付请求")
public class PaymentDTO {

    @NotBlank(message = "订单号不能为空")
    @Schema(description = "订单号")
    private String orderNo;

    @NotNull(message = "支付方式不能为空")
    @Schema(description = "支付方式: 1-支付宝 2-微信 3-余额")
    private Integer payType;

    @Schema(description = "支付金额")
    private BigDecimal amount;
}
