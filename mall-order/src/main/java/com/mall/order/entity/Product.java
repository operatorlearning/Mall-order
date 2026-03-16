package com.mall.order.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/**
 * 商品实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_product")
public class Product extends BaseEntity {

    /** 商品名称 */
    private String name;

    /** 商品描述 */
    private String description;

    /** 分类ID */
    private Long categoryId;

    /** 商品价格(元) */
    private BigDecimal price;

    /** 原价(元) */
    private BigDecimal originalPrice;

    /** 库存 */
    private Integer stock;

    /** 销量 */
    private Integer sales;

    /** 主图URL */
    private String mainImage;

    /** 图片列表(JSON) */
    private String images;

    /** 商品详情(富文本) */
    private String detail;

    /** 状态: 0-下架 1-上架 */
    private Integer status;

    /** 乐观锁版本号 - 用于并发库存扣减 */
    @Version
    private Integer version;
}
