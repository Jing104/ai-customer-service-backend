package com.jing.history;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * 问答历史模块启动类
 */
@EnableFeignClients(basePackages = {"com.jing"})
@SpringBootApplication(scanBasePackages = {"com.jing"})
@EnableDiscoveryClient
public class HistoryApplication {
    public static void main(String[] args) {
        SpringApplication.run(HistoryApplication.class, args);
    }
}

