package com.mall.order.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 秒杀活动视图
 */
@Data
@Schema(description = "秒杀活动信息")
public class SeckillActivityVO {

    @Schema(description = "活动ID")
    private Long id;

    @Schema(description = "活动名称")
    private String name;

    @Schema(description = "商品ID")
    private Long productId;

    @Schema(description = "商品名称")
    private String productName;

    @Schema(description = "商品图片")
    private String productImage;

    @Schema(description = "秒杀价")
    private BigDecimal seckillPrice;

    @Schema(description = "原价")
    private BigDecimal originalPrice;

    @Schema(description = "剩余库存")
    private Integer remainStock;

    @Schema(description = "每人限购")
    private Integer limitCount;

    @Schema(description = "开始时间")
    private LocalDateTime startTime;

    @Schema(description = "结束时间")
    private LocalDateTime endTime;

    @Schema(description = "活动状态: 0-未开始 1-进行中 2-已结束")
    private Integer status;

    @Schema(description = "状态描述")
    private String statusDesc;
}
