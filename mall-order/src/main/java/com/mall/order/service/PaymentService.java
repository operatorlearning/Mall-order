package com.mall.order.service;

import com.mall.order.dto.PaymentDTO;

/**
 * 支付服务接口
 */
public interface PaymentService {

    /**
     * 创建支付单
     * @return 支付流水号
     */
    String createPayment(PaymentDTO dto);

    /**
     * 模拟支付回调
     * 1. 验证支付金额
     * 2. 更新支付状态
     * 3. 更新订单状态
     */
    void paymentCallback(String paymentNo, boolean success);

    /**
     * 查询支付状态
     */
    Integer queryPaymentStatus(String orderNo);
}
