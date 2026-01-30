package com.jing.config;



import com.jing.util.ThreadLocalUtil;
import feign.RequestInterceptor;
import feign.RequestTemplate;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.servlet.http.HttpServletRequest;

/**
 * 各模块调用的时候由于common里面配置的鉴权，还是会报401，后续优化，暂用Feignoken配置
 */
@Configuration
public class FeignTokenInterceptor implements RequestInterceptor {
    @Override
    public void apply(RequestTemplate template) {
        String token = null;
        String userId = null;
        String userName = null;

        // 1. 尝试从 RequestContextHolder 获取 (同步调用场景)
        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attributes != null) {
            HttpServletRequest request = attributes.getRequest();
            token = request.getHeader("Authorization");
            userId = request.getHeader("X-USER-ID");
            userName = request.getHeader("X-USER-NAME");
        }

        // 2. 如果 RequestContext 中缺失，尝试从 ThreadLocalUtil 获取 (异步/子线程场景)
        // 注意：这里是只要缺少任意一个关键信息，都尝试去 ThreadLocal 找补
        Object context = ThreadLocalUtil.get();
        if (context instanceof java.util.Map) {
            java.util.Map<?, ?> map = (java.util.Map<?, ?>) context;
            
            if (token == null || token.isEmpty()) {
                Object val = map.get("token");
                if (val instanceof String) token = (String) val;
            }
            if (userId == null || userId.isEmpty()) {
                Object val = map.get("id");
                if (val != null) userId = String.valueOf(val);
            }
            if (userName == null || userName.isEmpty()) {
                Object val = map.get("userName");
                if (val instanceof String) userName = (String) val;
            }
        }

        if (token != null && !token.isEmpty()) {
            template.header("Authorization", token);
        }
        if (userId != null && !userId.isEmpty()) {
            template.header("X-USER-ID", userId);
        }
        if (userName != null && !userName.isEmpty()) {
            template.header("X-USER-NAME", userName);
        }
    }
}

