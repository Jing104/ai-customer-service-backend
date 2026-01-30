package com.jing.config;

import com.jing.interceptors.UserContextInterceptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * web白名单，代码复用
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {
    @Autowired
    private UserContextInterceptor userContextInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(userContextInterceptor)
                .excludePathPatterns("/user/login", "/user/login", "/user/register", "/user/getVerificationCode", "/user/getUpdatePwdCode",
                        "/doc.html", "/favicon.ico",
                        "/swagger-resources/**",
                        "/swagger-ui/**",
                        "/v2/api-docs",
                        "/v3/api-docs",
                        "/webjars/**",
                        "/error"
                        );
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**")
                .allowedOrigins("*")
                .allowedMethods("PUT","POST","GET","PATCH")
                .allowedHeaders("*")
                .maxAge(3600);
                 /*.allowCredentials(true)*/
    }
}

