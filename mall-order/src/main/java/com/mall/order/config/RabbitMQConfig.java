package com.mall.order.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.HashMap;
import java.util.Map;

/**
 * RabbitMQ配置
 * 1. 订单创建队列: 异步处理订单创建
 * 2. 订单延迟队列: 超时未支付自动取消 (基于死信队列实现延迟)
 * 3. 库存回滚队列: 订单取消后归还库存
 */
@Configuration
public class RabbitMQConfig {

    // ==================== 交换机 ====================
    public static final String ORDER_EXCHANGE = "order.exchange";
    public static final String ORDER_DEAD_LETTER_EXCHANGE = "order.dead.letter.exchange";

    // ==================== 队列 ====================
    /** 订单创建队列 */
    public static final String ORDER_CREATE_QUEUE = "order.create.queue";
    /** 订单延迟队列 (等待支付, 超时进入死信) */
    public static final String ORDER_DELAY_QUEUE = "order.delay.queue";
    /** 订单取消队列 (死信队列, 处理超时未支付) */
    public static final String ORDER_CANCEL_QUEUE = "order.cancel.queue";
    /** 库存回滚队列 */
    public static final String STOCK_ROLLBACK_QUEUE = "stock.rollback.queue";

    // ==================== Routing Key ====================
    public static final String ORDER_CREATE_KEY = "order.create";
    public static final String ORDER_DELAY_KEY = "order.delay";
    public static final String ORDER_CANCEL_KEY = "order.cancel";
    public static final String STOCK_ROLLBACK_KEY = "stock.rollback";

    /** 订单支付超时时间: 30分钟 (毫秒) */
    private static final int ORDER_TTL = 30 * 60 * 1000;

    // ==================== 交换机声明 ====================

    @Bean
    public DirectExchange orderExchange() {
        return ExchangeBuilder.directExchange(ORDER_EXCHANGE).durable(true).build();
    }

    @Bean
    public DirectExchange orderDeadLetterExchange() {
        return ExchangeBuilder.directExchange(ORDER_DEAD_LETTER_EXCHANGE).durable(true).build();
    }

    // ==================== 队列声明 ====================

    /** 订单创建队列 */
    @Bean
    public Queue orderCreateQueue() {
        return QueueBuilder.durable(ORDER_CREATE_QUEUE).build();
    }

    /**
     * 订单延迟队列 - 使用TTL + 死信队列实现延迟消息
     * 消息在此队列中等待30分钟, 超时后转发到死信交换机
     */
    @Bean
    public Queue orderDelayQueue() {
        Map<String, Object> args = new HashMap<>();
        args.put("x-dead-letter-exchange", ORDER_DEAD_LETTER_EXCHANGE);
        args.put("x-dead-letter-routing-key", ORDER_CANCEL_KEY);
        args.put("x-message-ttl", ORDER_TTL);
        return QueueBuilder.durable(ORDER_DELAY_QUEUE).withArguments(args).build();
    }

    /** 订单取消队列 (死信队列) - 处理超时未支付的订单 */
    @Bean
    public Queue orderCancelQueue() {
        return QueueBuilder.durable(ORDER_CANCEL_QUEUE).build();
    }

    /** 库存回滚队列 */
    @Bean
    public Queue stockRollbackQueue() {
        return QueueBuilder.durable(STOCK_ROLLBACK_QUEUE).build();
    }

    // ==================== 绑定关系 ====================

    @Bean
    public Binding orderCreateBinding() {
        return BindingBuilder.bind(orderCreateQueue()).to(orderExchange()).with(ORDER_CREATE_KEY);
    }

    @Bean
    public Binding orderDelayBinding() {
        return BindingBuilder.bind(orderDelayQueue()).to(orderExchange()).with(ORDER_DELAY_KEY);
    }

    @Bean
    public Binding orderCancelBinding() {
        return BindingBuilder.bind(orderCancelQueue()).to(orderDeadLetterExchange()).with(ORDER_CANCEL_KEY);
    }

    @Bean
    public Binding stockRollbackBinding() {
        return BindingBuilder.bind(stockRollbackQueue()).to(orderExchange()).with(STOCK_ROLLBACK_KEY);
    }

    // ==================== 消息转换器 ====================

    @Bean
    public MessageConverter jsonMessageConverter() {
        com.fasterxml.jackson.databind.ObjectMapper om = new com.fasterxml.jackson.databind.ObjectMapper();
        om.registerModule(new com.fasterxml.jackson.datatype.jsr310.JavaTimeModule());
        om.disable(com.fasterxml.jackson.databind.SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        return new Jackson2JsonMessageConverter(om);
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(jsonMessageConverter());
        // 消息发送确认
        template.setConfirmCallback((correlationData, ack, cause) -> {
            if (!ack) {
                // 消息发送失败, 记录日志或重试
                System.err.println("消息发送失败: " + cause);
            }
        });
        // 消息路由失败回调
        template.setReturnsCallback(returned -> {
            System.err.println("消息路由失败: " + returned.getMessage());
        });
        return template;
    }
}
