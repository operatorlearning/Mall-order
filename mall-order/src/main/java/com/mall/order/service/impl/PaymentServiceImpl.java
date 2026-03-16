package com.mall.order.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mall.order.common.ResultCode;
import com.mall.order.dto.PaymentDTO;
import com.mall.order.entity.Order;
import com.mall.order.entity.PaymentRecord;
import com.mall.order.enums.OrderStatus;
import com.mall.order.enums.PaymentStatus;
import com.mall.order.enums.PaymentType;
import com.mall.order.exception.BusinessException;
import com.mall.order.mapper.OrderMapper;
import com.mall.order.mapper.PaymentRecordMapper;
import com.mall.order.service.PaymentService;
import com.mall.order.util.SnowflakeIdGenerator;
import com.mall.order.util.UserContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * 支付服务实现 (模拟支付)
 * 真实项目中对接支付宝/微信支付SDK
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentServiceImpl implements PaymentService {

    private final PaymentRecordMapper paymentRecordMapper;
    private final OrderMapper orderMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public String createPayment(PaymentDTO dto) {
        Long userId = UserContext.getCurrentUserId();

        // 查询订单
        Order order = orderMapper.selectOne(
                new LambdaQueryWrapper<Order>()
                        .eq(Order::getOrderNo, dto.getOrderNo())
                        .eq(Order::getUserId, userId));

        if (order == null) {
            throw new BusinessException(ResultCode.ORDER_NOT_FOUND);
        }
        if (order.getStatus() != OrderStatus.UNPAID) {
            throw new BusinessException(ResultCode.ORDER_STATUS_ERROR, "订单状态不是待支付");
        }

        // 验证金额
        if (dto.getAmount() != null && dto.getAmount().compareTo(order.getPayAmount()) != 0) {
            throw new BusinessException(ResultCode.PAY_AMOUNT_ERROR);
        }

        // 创建支付记录
        String paymentNo = "PAY" + SnowflakeIdGenerator.generateOrderNo();
        PaymentRecord record = new PaymentRecord();
        record.setPaymentNo(paymentNo);
        record.setOrderNo(dto.getOrderNo());
        record.setUserId(userId);
        record.setAmount(order.getPayAmount());
        int payType = dto.getPayType();
        if (payType < 1 || payType > PaymentType.values().length) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "支付方式不合法");
        }
        record.setPayType(PaymentType.values()[payType - 1]);
        record.setStatus(PaymentStatus.PENDING);
        paymentRecordMapper.insert(record);

        log.info("支付单创建成功, paymentNo={}, orderNo={}, amount={}",
                paymentNo, dto.getOrderNo(), order.getPayAmount());
        return paymentNo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void paymentCallback(String paymentNo, boolean success) {
        // 查询支付记录
        PaymentRecord record = paymentRecordMapper.selectOne(
                new LambdaQueryWrapper<PaymentRecord>()
                        .eq(PaymentRecord::getPaymentNo, paymentNo));

        if (record == null) {
            throw new BusinessException(ResultCode.PAY_RECORD_NOT_FOUND);
        }

        if (record.getStatus() != PaymentStatus.PENDING) {
            log.warn("支付记录状态非待支付, paymentNo={}, status={}", paymentNo, record.getStatus());
            return;
        }

        if (success) {
            // 支付成功
            record.setStatus(PaymentStatus.SUCCESS);
            record.setPayTime(LocalDateTime.now());
            record.setCallbackTime(LocalDateTime.now());
            record.setTradeNo("MOCK_" + System.currentTimeMillis()); // 模拟第三方流水号
            paymentRecordMapper.updateById(record);

            // 更新订单状态
            Order order = orderMapper.selectOne(
                    new LambdaQueryWrapper<Order>()
                            .eq(Order::getOrderNo, record.getOrderNo()));
            if (order != null && order.getStatus() == OrderStatus.UNPAID) {
                order.setStatus(OrderStatus.PAID);
                order.setPayType(record.getPayType().getCode());
                order.setPayTime(LocalDateTime.now());
                orderMapper.updateById(order);
                log.info("订单支付成功, orderNo={}", record.getOrderNo());
            }
        } else {
            // 支付失败
            record.setStatus(PaymentStatus.FAILED);
            record.setCallbackTime(LocalDateTime.now());
            paymentRecordMapper.updateById(record);
            log.warn("订单支付失败, paymentNo={}", paymentNo);
        }
    }

    @Override
    public Integer queryPaymentStatus(String orderNo) {
        PaymentRecord record = paymentRecordMapper.selectOne(
                new LambdaQueryWrapper<PaymentRecord>()
                        .eq(PaymentRecord::getOrderNo, orderNo)
                        .orderByDesc(PaymentRecord::getCreateTime)
                        .last("LIMIT 1"));

        if (record == null) {
            return null;
        }
        return record.getStatus().getCode();
    }
}
