package com.jing.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.*;

/**
 * 线程池，主要是AI对话的时候，历史消息和知识库用了
 */
@Configuration
public class ThreadPoolConfig {

    @Bean
    public ExecutorService executorService() {

         return new ThreadPoolExecutor(
             5, 10, 60L, TimeUnit.SECONDS,
             new LinkedBlockingQueue<>(100),
             Executors.defaultThreadFactory(),
             new ThreadPoolExecutor.AbortPolicy()
         );
    }
}
