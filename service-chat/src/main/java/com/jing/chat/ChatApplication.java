package com.jing.chat;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * AI问答模块启动类
 */
@SpringBootApplication(scanBasePackages = {"com.jing"})
@EnableDiscoveryClient
@EnableFeignClients(basePackages = {"com.jing"})
public class ChatApplication {
    public static void main(String[] args) {
        SpringApplication.run(ChatApplication.class, args);
    }
}
