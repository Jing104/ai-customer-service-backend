package com.jing.auth;

import com.github.xiaoymin.knife4j.spring.annotations.EnableKnife4j;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * jing104
 * 用户模块启动类
 */
@EnableKnife4j
@SpringBootApplication(scanBasePackages = {"com.jing"})
@EnableDiscoveryClient
@EnableFeignClients(basePackages = {"com.jing"})
public class AuthApplication {
    Integer
    public static void main(String[] args) {
        SpringApplication.run(AuthApplication.class, args);
    }
}
