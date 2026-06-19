package com.csrs.common.log.aspect;

import com.csrs.common.log.annotation.Log;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.Optional;

/**
 * 操作日志 AOP 切面
 *
 * @author CSRS Team
 */
@Slf4j
@Aspect
@Component
public class LogAspect {

    @Pointcut("@annotation(com.csrs.common.log.annotation.Log)")
    public void logPointcut() {}

    @Around("logPointcut()")
    public Object around(ProceedingJoinPoint joinPoint) throws Throwable {
        long start = System.currentTimeMillis();
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        Log logAnn = signature.getMethod().getAnnotation(Log.class);
        String reqInfo = getRequestInfo();
        String opName = logAnn.value().isEmpty() ? signature.getMethod().getName() : logAnn.value();

        log.info("【{}】{} —— 开始 | {}", logAnn.category(), opName, reqInfo);
        try {
            Object result = joinPoint.proceed();
            log.info("【{}】{} —— 完成 | {}ms", logAnn.category(), opName, System.currentTimeMillis() - start);
            return result;
        } catch (Throwable e) {
            log.error("【{}】{} —— 异常 | {}", logAnn.category(), opName, e.getMessage());
            throw e;
        }
    }

    private String getRequestInfo() {
        return Optional.ofNullable(RequestContextHolder.getRequestAttributes())
            .filter(ServletRequestAttributes.class::isInstance)
            .map(ServletRequestAttributes.class::cast)
            .map(ServletRequestAttributes::getRequest)
            .map(req -> req.getMethod() + " " + req.getRequestURI())
            .orElse("N/A");
    }
}
