package com.mall.order.service;

import com.mall.order.dto.SeckillRequestDTO;
import com.mall.order.vo.SeckillActivityVO;

import java.util.List;

/**
 * 秒杀服务接口
 */
public interface SeckillService {

    /**
     * 获取秒杀活动列表
     */
    List<SeckillActivityVO> listActivities();

    /**
     * 获取秒杀活动详情
     */
    SeckillActivityVO getActivityDetail(Long activityId);

    /**
     * 执行秒杀
     * 1. 校验活动状态、时间
     * 2. 限流: 令牌桶/滑动窗口
     * 3. 防重复: Redis标记
     * 4. Redis预减库存 (Lua脚本)
     * 5. 异步创建秒杀订单
     * 6. 发送延迟关单消息
     *
     * @return 订单号
     */
    String doSeckill(SeckillRequestDTO dto);

    /**
     * 预热秒杀库存到Redis
     */
    void warmUp(Long activityId);
}
