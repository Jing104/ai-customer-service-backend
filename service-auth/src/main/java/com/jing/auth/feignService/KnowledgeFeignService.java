package com.jing.auth.feignService;

import org.springframework.cloud.openfeign.FeignClient;

@FeignClient(name = "service-knowledge",path = "/knowledge")
public interface KnowledgeFeignService {
}
