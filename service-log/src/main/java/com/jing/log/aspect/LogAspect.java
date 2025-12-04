package com.jing.log.aspect;

import com.jing.log.entity.OperationLog;
import com.jing.log.service.ILogService;
import com.jing.util.ThreadLocalUtil;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.servlet.http.HttpServletRequest;
import java.lang.reflect.Method;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Map;

@Aspect
@Component
public class LogAspect {

    @Autowired
    private ILogService logService;

    @Pointcut("execution(* com.jing..controller..*(..))")
    public void logPointcut() {}

    @Around("logPointcut()")
    public Object logAround(ProceedingJoinPoint joinPoint) throws Throwable {
        HttpServletRequest request = ((ServletRequestAttributes) RequestContextHolder.getRequestAttributes()).getRequest();

        String userName = "anonymous";

        // 从 ThreadLocal 提取用户名（优先）
        Object threadLocalData = ThreadLocalUtil.get();
        if (threadLocalData instanceof Map) {
            Object name = ((Map<?, ?>) threadLocalData).get("userName");
            if (name != null) {
                userName = name.toString();
            }
        }

        // 如果仍为 anonymous，尝试从参数中获取
        if ("anonymous".equals(userName)) {
            Object[] args = joinPoint.getArgs();
            for (Object arg : args) {
                try {
                    Method getUserNameMethod = arg.getClass().getMethod("getUserName");
                    Object val = getUserNameMethod.invoke(arg);
                    if (val != null && !val.toString().isEmpty()) {
                        userName = val.toString();
                        break;
                    }
                } catch (Exception ignored) {
                }
            }
        }

        String uri = request.getRequestURI();
        String ip = request.getRemoteAddr();
        String method = joinPoint.getSignature().toShortString();
        String params = Arrays.toString(joinPoint.getArgs());

        Object result = joinPoint.proceed();

        OperationLog log = new OperationLog();
        log.setUserName(userName);
        log.setUri(uri);
        log.setMethod(method);
        log.setIp(ip);
        log.setParams(params);
        try {
            log.setResult(result == null ? "null" : result.toString());
        } catch (Exception e) {
            log.setResult("【序列化结果失败】");
        }

        log.setCreateTime(LocalDateTime.now());

        logService.save(log);
        return result;
    }
}
