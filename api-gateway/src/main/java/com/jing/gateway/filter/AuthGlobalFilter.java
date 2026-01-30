package com.jing.gateway.filter;

import com.auth0.jwt.exceptions.JWTVerificationException;
import com.auth0.jwt.exceptions.TokenExpiredException;
import com.jing.gateway.config.AuthProperties;
import com.jing.util.JwtUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.Map;

/**
 * 网关鉴权
 */
@Slf4j
@Component
public class AuthGlobalFilter implements GlobalFilter, Ordered {

    @Autowired
    private StringRedisTemplate redisTemplate;

    @Autowired
    private AuthProperties authProperties;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, org.springframework.cloud.gateway.filter.GatewayFilterChain chain) {
        String path = exchange.getRequest().getURI().getPath();

        // 白名单路径
        if (authProperties.getWhitelist() != null) {
            for (String allowPath : authProperties.getWhitelist()) {
                if (path.contains(allowPath)) {
                    return chain.filter(exchange);
                }
            }
        }

        String token = exchange.getRequest().getHeaders().getFirst("Authorization");

        if (token == null || token.isEmpty()) {
            exchange.getResponse().setStatusCode(org.springframework.http.HttpStatus.UNAUTHORIZED);
            return exchange.getResponse().setComplete();
        }

        try {
            String redisToken = redisTemplate.opsForValue().get(token);
            if (redisToken == null) {
                exchange.getResponse().setStatusCode(org.springframework.http.HttpStatus.UNAUTHORIZED);
                return exchange.getResponse().setComplete();
            }

            Map<String, Object> claims = JwtUtil.parseToken(token);
            String userId = claims.get("id").toString();
            String userName = claims.get("userName").toString();

            // 添加 X-USER-ID 到请求头中
            ServerWebExchange newExchange = exchange.mutate()
                    .request(builder -> builder.header("X-USER-ID", userId))
                    .request(builder -> builder.header("X-USER-NAME", userName))
                    .build();

            return chain.filter(newExchange);
        } catch (TokenExpiredException e) {
            log.error("Token 已过期", e);
            exchange.getResponse().setStatusCode(org.springframework.http.HttpStatus.UNAUTHORIZED);
            exchange.getResponse().getHeaders().add("X-Auth-Error", "Token Expired");
            return exchange.getResponse().setComplete();
        } catch (JWTVerificationException e) {
            log.error("Token 校验失败", e);
            exchange.getResponse().setStatusCode(org.springframework.http.HttpStatus.UNAUTHORIZED);
            exchange.getResponse().getHeaders().add("X-Auth-Error", "Invalid Token");
            return exchange.getResponse().setComplete();
        } catch (Exception e) {
            log.error("Token 解析失败", e);
            exchange.getResponse().setStatusCode(org.springframework.http.HttpStatus.UNAUTHORIZED);
            return exchange.getResponse().setComplete();
        }
    }

    @Override
    public int getOrder() {
        return -1; //优先级越小越优先
    }
}
