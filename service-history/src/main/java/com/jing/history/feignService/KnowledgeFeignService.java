package com.jing.history.feignService;

import org.springframework.cloud.openfeign.FeignClient;

@FeignClient(name = "service-knowledge",path = "/knowledge")
public interface KnowledgeFeignService {
}
