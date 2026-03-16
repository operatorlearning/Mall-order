package com.mall.order.aspect;

import com.alibaba.fastjson2.JSON;
import com.mall.order.annotation.OperLog;
import com.mall.order.entity.OperationLog;
import com.mall.order.mapper.OperationLogMapper;
import com.mall.order.util.UserContext;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.lang.reflect.Method;

/**
 * 操作日志AOP切面
 * 拦截标注@OperLog的方法, 自动记录操作日志
 * 异步写入数据库, 不影响业务性能
 */
@Slf4j
@Aspect
@Component
@RequiredArgsConstructor
public class OperationLogAspect {

    private final OperationLogMapper logMapper;

    @Pointcut("@annotation(com.mall.order.annotation.OperLog)")
    public void logPointcut() {}

    @Around("logPointcut()")
    public Object around(ProceedingJoinPoint point) throws Throwable {
        long startTime = System.currentTimeMillis();
        OperationLog operLog = new OperationLog();

        try {
            // 获取注解信息
            MethodSignature signature = (MethodSignature) point.getSignature();
            Method method = signature.getMethod();
            OperLog annotation = method.getAnnotation(OperLog.class);

            operLog.setModule(annotation.module());
            operLog.setOperation(annotation.operation());
            operLog.setMethod(point.getTarget().getClass().getName() + "." + method.getName());

            // 获取请求信息
            ServletRequestAttributes attributes =
                    (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attributes != null) {
                HttpServletRequest request = attributes.getRequest();
                operLog.setUrl(request.getRequestURI());
                operLog.setIp(getClientIp(request));
            }

            // 请求参数 (截取前2000字符)
            String params = JSON.toJSONString(point.getArgs());
            operLog.setParams(params.length() > 2000 ? params.substring(0, 2000) : params);

            // 用户信息
            Long userId = UserContext.getCurrentUserId();
            String username = UserContext.getCurrentUsername();
            operLog.setUserId(userId);
            operLog.setUsername(username);

            // 执行目标方法
            Object result = point.proceed();

            operLog.setStatus(1); // 成功
            operLog.setDuration(System.currentTimeMillis() - startTime);

            // 异步保存日志
            saveLog(operLog);

            return result;

        } catch (Exception e) {
            operLog.setStatus(0); // 失败
            operLog.setDuration(System.currentTimeMillis() - startTime);
            String errorMsg = e.getMessage();
            operLog.setErrorMsg(errorMsg != null && errorMsg.length() > 2000
                    ? errorMsg.substring(0, 2000) : errorMsg);

            saveLog(operLog);
            throw e;
        }
    }

    /**
     * 异步保存日志
     */
    @Async("orderExecutor")
    public void saveLog(OperationLog log) {
        try {
            logMapper.insert(log);
        } catch (Exception e) {
            OperationLogAspect.log.error("保存操作日志失败", e);
        }
    }

    /**
     * 获取客户端IP
     */
    private String getClientIp(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("Proxy-Client-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("WL-Proxy-Client-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddr();
        }
        // 多级代理, 取第一个
        if (ip != null && ip.contains(",")) {
            ip = ip.split(",")[0].trim();
        }
        return ip;
    }
}
