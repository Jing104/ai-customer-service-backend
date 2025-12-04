package com.jing.knowledge.feignService;

import org.springframework.cloud.openfeign.FeignClient;

@FeignClient(name = "service-chat",path = "/chat")
public interface ChatFeignService {
    
}
