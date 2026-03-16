package com.mall.order.common;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 响应状态码枚举
 */
@Getter
@AllArgsConstructor
public enum ResultCode {

    SUCCESS(200, "操作成功"),
    FAIL(500, "操作失败"),

    // ==================== 认证相关 1001-1099 ====================
    UNAUTHORIZED(1001, "未登录或Token已过期"),
    TOKEN_EXPIRED(1002, "Token已过期"),
    TOKEN_INVALID(1003, "Token无效"),
    ACCESS_DENIED(1004, "权限不足"),
    ACCOUNT_DISABLED(1005, "账号已被禁用"),
    ACCOUNT_LOCKED(1006, "账号已被锁定"),
    USERNAME_EXISTS(1007, "用户名已存在"),
    PHONE_EXISTS(1008, "手机号已注册"),
    LOGIN_FAILED(1009, "用户名或密码错误"),

    // ==================== 参数相关 2001-2099 ====================
    PARAM_ERROR(2001, "参数错误"),
    PARAM_MISSING(2002, "缺少必要参数"),
    PARAM_TYPE_ERROR(2003, "参数类型错误"),

    // ==================== 商品相关 3001-3099 ====================
    PRODUCT_NOT_FOUND(3001, "商品不存在"),
    PRODUCT_OFF_SHELF(3002, "商品已下架"),
    STOCK_NOT_ENOUGH(3003, "库存不足"),
    STOCK_DEDUCT_FAIL(3004, "库存扣减失败"),

    // ==================== 订单相关 4001-4099 ====================
    ORDER_NOT_FOUND(4001, "订单不存在"),
    ORDER_STATUS_ERROR(4002, "订单状态异常"),
    ORDER_CREATE_FAIL(4003, "订单创建失败"),
    ORDER_CANCEL_FAIL(4004, "订单取消失败"),
    ORDER_PAY_TIMEOUT(4005, "订单支付超时"),
    ORDER_ALREADY_PAID(4006, "订单已支付"),
    ORDER_REPEAT(4007, "请勿重复下单"),

    // ==================== 秒杀相关 5001-5099 ====================
    SECKILL_NOT_START(5001, "秒杀活动未开始"),
    SECKILL_ENDED(5002, "秒杀活动已结束"),
    SECKILL_SOLD_OUT(5003, "已抢完"),
    SECKILL_REPEATED(5004, "不可重复参与秒杀"),
    SECKILL_LIMIT(5005, "操作频繁，请稍后再试"),

    // ==================== 支付相关 6001-6099 ====================
    PAY_FAIL(6001, "支付失败"),
    PAY_AMOUNT_ERROR(6002, "支付金额不一致"),
    PAY_RECORD_NOT_FOUND(6003, "支付记录不存在"),

    // ==================== 系统相关 9001-9099 ====================
    SYSTEM_ERROR(9001, "系统异常"),
    RATE_LIMIT(9002, "请求过于频繁，请稍后再试"),
    IDEMPOTENT_ERROR(9003, "请勿重复提交"),
    DISTRIBUTED_LOCK_FAIL(9004, "系统繁忙，请稍后再试");

    private final int code;
    private final String message;
}
