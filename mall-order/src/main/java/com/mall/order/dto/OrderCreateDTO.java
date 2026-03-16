package com.mall.order.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

/**
 * 创建订单请求
 */
@Data
@Schema(description = "创建订单请求")
public class OrderCreateDTO {

    @NotEmpty(message = "订单项不能为空")
    @Valid
    @Schema(description = "订单商品列表")
    private List<OrderItemDTO> items;

    @NotBlank(message = "收货地址不能为空")
    @Schema(description = "收货地址")
    private String address;

    @NotBlank(message = "收货人不能为空")
    @Schema(description = "收货人姓名")
    private String receiver;

    @NotBlank(message = "收货人电话不能为空")
    @Schema(description = "收货人电话")
    private String receiverPhone;

    @Schema(description = "订单备注")
    private String remark;

    @Schema(description = "幂等性Token (防重复提交)")
    private String idempotentToken;
}
