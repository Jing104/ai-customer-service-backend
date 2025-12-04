package com.jing.knowledge.feignService;

import org.springframework.cloud.openfeign.FeignClient;

@FeignClient(name = "service-history",path = "/history")
public interface HistoryFeignService {
}
