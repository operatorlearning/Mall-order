package com.mall.order.aspect;

import com.mall.order.annotation.RateLimit;
import com.mall.order.common.Constants;
import com.mall.order.common.ResultCode;
import com.mall.order.exception.BusinessException;
import com.mall.order.util.UserContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import java.lang.reflect.Method;
import java.util.Collections;

/**
 * 接口限流AOP切面
 * 基于Redis + Lua脚本实现滑动窗口限流
 * 按用户维度限流, 防止恶意刷接口
 */
@Slf4j
@Aspect
@Component
@RequiredArgsConstructor
public class RateLimitAspect {

    private final RedisTemplate<String, Object> redisTemplate;
    private final DefaultRedisScript<Long> rateLimitScript;

    @Around("@annotation(com.mall.order.annotation.RateLimit)")
    public Object around(ProceedingJoinPoint point) throws Throwable {
        MethodSignature signature = (MethodSignature) point.getSignature();
        Method method = signature.getMethod();
        RateLimit rateLimit = method.getAnnotation(RateLimit.class);

        // 限流key: 用户ID + 方法名
        Long userId = UserContext.getCurrentUserId();
        String key = Constants.REDIS_RATE_LIMIT +
                (userId != null ? userId : "anonymous") + ":" +
                method.getDeclaringClass().getSimpleName() + ":" +
                method.getName();

        // 执行限流Lua脚本
        Long allowed = redisTemplate.execute(
                rateLimitScript,
                Collections.singletonList(key),
                rateLimit.count(),
                rateLimit.period()
        );

        if (allowed == null || allowed == 0) {
            log.warn("接口限流触发, key={}, limit={}/{}", key, rateLimit.count(), rateLimit.period());
            throw new BusinessException(ResultCode.RATE_LIMIT.getCode(), rateLimit.message());
        }

        return point.proceed();
    }
}
