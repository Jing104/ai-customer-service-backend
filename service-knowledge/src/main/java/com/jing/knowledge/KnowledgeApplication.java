package com.jing.knowledge;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * 知识库模块启动类
 */
@SpringBootApplication(scanBasePackages = {"com.jing"})
@EnableDiscoveryClient
@EnableFeignClients(basePackages = {"com.jing"})
public class KnowledgeApplication {
    public static void main(String[] args) {
        SpringApplication.run(KnowledgeApplication.class, args);
    }
}
