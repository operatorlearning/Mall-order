package com.mall.order.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 商品分类实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_product_category")
public class ProductCategory extends BaseEntity {

    /** 分类名称 */
    private String name;

    /** 父分类ID (0-顶级分类) */
    private Long parentId;

    /** 排序值 */
    private Integer sort;

    /** 分类图标 */
    private String icon;

    /** 状态: 0-禁用 1-启用 */
    private Integer status;
}
