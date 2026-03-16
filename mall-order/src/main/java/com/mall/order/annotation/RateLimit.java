package com.mall.order.annotation;

import java.lang.annotation.*;

/**
 * 接口限流注解
 * 基于用户维度的滑动窗口限流
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface RateLimit {

    /** 时间窗口内最大请求次数 */
    int count() default 10;

    /** 时间窗口(秒) */
    int period() default 1;

    /** 限流提示信息 */
    String message() default "请求过于频繁，请稍后再试";
}
