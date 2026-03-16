package com.mall.order.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mall.order.entity.Product;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

/**
 * 商品Mapper
 */
@Mapper
public interface ProductMapper extends BaseMapper<Product> {

    /**
     * 扣减库存 (乐观锁方式)
     * WHERE stock >= quantity 防止超卖
     *
     * @param id       商品ID
     * @param quantity 扣减数量
     * @return 影响行数
     */
    @Update("UPDATE t_product SET stock = stock - #{quantity}, sales = sales + #{quantity}, " +
            "version = version + 1 " +
            "WHERE id = #{id} AND stock >= #{quantity} AND deleted = 0")
    int deductStock(@Param("id") Long id, @Param("quantity") int quantity);

    /**
     * 回滚库存
     *
     * @param id       商品ID
     * @param quantity 回滚数量
     * @return 影响行数
     */
    @Update("UPDATE t_product SET stock = stock + #{quantity}, sales = sales - #{quantity}, " +
            "version = version + 1 " +
            "WHERE id = #{id} AND deleted = 0")
    int rollbackStock(@Param("id") Long id, @Param("quantity") int quantity);
}
