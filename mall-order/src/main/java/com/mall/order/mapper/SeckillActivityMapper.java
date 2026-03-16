package com.mall.order.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mall.order.entity.SeckillActivity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

/**
 * 秒杀活动Mapper
 */
@Mapper
public interface SeckillActivityMapper extends BaseMapper<SeckillActivity> {

    /**
     * 乐观锁扣减秒杀库存
     */
    @Update("UPDATE t_seckill_activity SET stock_count = stock_count - 1, sold_count = sold_count + 1, " +
            "version = version + 1 " +
            "WHERE id = #{id} AND stock_count > 0 AND deleted = 0")
    int deductStock(@Param("id") Long id);
}
