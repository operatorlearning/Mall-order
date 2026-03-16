package com.mall.order.service;

import com.mall.order.common.PageResult;
import com.mall.order.dto.OrderCreateDTO;
import com.mall.order.vo.OrderVO;

/**
 * 订单服务接口
 */
public interface OrderService {

    /**
     * 创建订单
     * 1. 幂等性校验
     * 2. 验证商品、库存
     * 3. Redis预减库存
     * 4. 生成订单号 (雪花算法)
     * 5. 创建订单 + 订单项
     * 6. 数据库扣减库存 (乐观锁)
     * 7. 发送延迟消息 (超时自动关单)
     *
     * @return 订单号
     */
    String createOrder(OrderCreateDTO dto);

    /**
     * 查询订单详情
     */
    OrderVO getOrderDetail(String orderNo);

    /**
     * 分页查询我的订单
     */
    PageResult<OrderVO> listMyOrders(Integer pageNum, Integer pageSize, Integer status);

    /**
     * 取消订单
     * 1. 校验订单状态 (只有待支付可取消)
     * 2. 更新订单状态
     * 3. 回滚库存 (Redis + DB)
     */
    void cancelOrder(String orderNo);

    /**
     * 超时自动取消订单 (MQ延迟队列回调)
     */
    void autoCancelOrder(String orderNo);

    /**
     * 确认收货
     */
    void confirmReceive(String orderNo);

    /**
     * 获取幂等性Token (防重复提交)
     */
    String getIdempotentToken();
}
