package com.jing.interceptors;


import com.jing.util.JwtUtil;
import com.jing.util.ThreadLocalUtil;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Map;

/**
 * 鉴权拦截
 */
@Component
public class LoginInterceptor implements HandlerInterceptor {
    @Autowired
    private StringRedisTemplate stringRedisTemplate;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String token = request.getHeader("Authorization");
        String requestURI = request.getRequestURI();

        // 添加日志记录
        System.out.println("Request URI: " + requestURI);
        System.out.println("Token: " + token);

        if (token == null || token.isEmpty()) {
            System.out.println("No token found, sending 401 response");
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            return false;
        }

        try {
            ValueOperations<String, String> operations = stringRedisTemplate.opsForValue();
            String redisToken = operations.get(token);
            if (redisToken == null) {
                System.out.println("Invalid token, sending 401 response");
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                return false;
            }
            Map<String, Object> claims = JwtUtil.parseToken(token);
            claims.put("token", token);
            ThreadLocalUtil.set(claims);
            return true;        } catch (Exception e) {
            System.out.println("Token validation failed, sending 401 response");
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            return false;
        }
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) throws Exception {
        ThreadLocalUtil.remove();
    }
}
