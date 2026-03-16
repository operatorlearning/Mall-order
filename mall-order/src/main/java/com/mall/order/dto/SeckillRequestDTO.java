package com.mall.order.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 秒杀请求
 */
@Data
@Schema(description = "秒杀请求")
public class SeckillRequestDTO {

    @NotNull(message = "秒杀活动ID不能为空")
    @Schema(description = "秒杀活动ID")
    private Long activityId;

    @Schema(description = "收货地址")
    private String address;

    @Schema(description = "收货人")
    private String receiver;

    @Schema(description = "收货人电话")
    private String receiverPhone;
}
