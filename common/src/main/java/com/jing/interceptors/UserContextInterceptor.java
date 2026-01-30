package com.jing.interceptors;

import com.jing.util.ThreadLocalUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.net.URLDecoder;
import java.util.HashMap;
import java.util.Map;

/**
 * 用户上下文拦截器
 * 职责：仅负责从网关透传的 Header 中提取用户信息，不再重复校验 Redis
 */
@Slf4j
@Component
public class UserContextInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        // 1. 直接读取网关在 AuthGlobalFilter 中设置的透传 Header
        String userId = request.getHeader("X-USER-ID");
        String userName = request.getHeader("X-USER-NAME");

        // 2. 校验：如果 Header 为空，说明请求可能绕过了网关，出于安全考虑予以拦截
        if (!StringUtils.hasText(userId)) {
            log.error("拦截到非法请求：未经过网关鉴权或 Header 缺失。路径: {}", request.getRequestURI());
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            return false;
        }

        // 3. 将解析出的 ID 封装，存入 ThreadLocal 供后续 Service 业务代码使用
        Map<String, Object> claims = new HashMap<>();
        claims.put("id", Integer.valueOf(userId));
        // 解码并存入 Map
        if (userName != null) {
            claims.put("userName",userName);
        }
        // 可选：如果业务代码仍需用到 token 字符串，可以继续保留
        claims.put("token", request.getHeader("Authorization"));

        ThreadLocalUtil.set(claims);
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        // 4. 必须清理 ThreadLocal，防止 Tomcat 线程池导致的内存泄漏和数据污染
        ThreadLocalUtil.remove();
    }
}