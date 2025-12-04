package com.jing.auth.feignService;

import org.springframework.cloud.openfeign.FeignClient;

@FeignClient(name = "service-chat",path = "/chat")
public interface ChatFeignService {

}
