package com.mall.order.mq;

import com.mall.order.config.RabbitMQConfig;
import com.mall.order.service.OrderService;
import com.rabbitmq.client.Channel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * 订单MQ消费者
 *
 * 1. 订单取消队列: 处理超时未支付的订单 (死信队列)
 * 2. 库存回滚队列: 订单取消后归还库存
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrderMessageConsumer {

    private final OrderService orderService;

    /**
     * 监听订单取消队列 (死信队列)
     * 当订单在延迟队列中超过30分钟后, 消息会被转发到此队列
     * 自动取消超时未支付的订单
     */
    @RabbitListener(queues = RabbitMQConfig.ORDER_CANCEL_QUEUE)
    public void handleOrderCancel(String orderNo, Message message, Channel channel)
            throws IOException {
        long deliveryTag = message.getMessageProperties().getDeliveryTag();

        try {
            log.info("收到超时取消消息, orderNo={}", orderNo);
            orderService.autoCancelOrder(orderNo);
            // 手动ACK
            channel.basicAck(deliveryTag, false);
            log.info("超时订单处理完成, orderNo={}", orderNo);
        } catch (Exception e) {
            log.error("处理超时取消消息失败, orderNo={}", orderNo, e);
            // 拒绝消息, 不重新入队 (避免无限循环)
            channel.basicReject(deliveryTag, false);
        }
    }

    /**
     * 监听库存回滚队列
     * 订单取消时, 异步归还库存
     */
    @RabbitListener(queues = RabbitMQConfig.STOCK_ROLLBACK_QUEUE)
    public void handleStockRollback(String orderNo, Message message, Channel channel)
            throws IOException {
        long deliveryTag = message.getMessageProperties().getDeliveryTag();

        try {
            log.info("收到库存回滚消息, orderNo={}", orderNo);
            // 库存回滚已在cancelOrder中处理, 此处做日志记录和监控
            channel.basicAck(deliveryTag, false);
            log.info("库存回滚消息处理完成, orderNo={}", orderNo);
        } catch (Exception e) {
            log.error("处理库存回滚消息失败, orderNo={}", orderNo, e);
            channel.basicReject(deliveryTag, false);
        }
    }

    /**
     * 监听订单创建队列
     * 用于异步处理后续逻辑 (如:发送通知,更新统计等)
     */
    @RabbitListener(queues = RabbitMQConfig.ORDER_CREATE_QUEUE)
    public void handleOrderCreate(String orderNo, Message message, Channel channel)
            throws IOException {
        long deliveryTag = message.getMessageProperties().getDeliveryTag();

        try {
            log.info("收到订单创建通知, orderNo={}", orderNo);
            // 可在此处: 发送短信/邮件通知、更新商品销量统计等
            channel.basicAck(deliveryTag, false);
        } catch (Exception e) {
            log.error("处理订单创建通知失败, orderNo={}", orderNo, e);
            channel.basicReject(deliveryTag, false);
        }
    }
}
