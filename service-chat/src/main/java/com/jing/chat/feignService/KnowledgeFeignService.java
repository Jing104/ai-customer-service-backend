package com.jing.chat.feignService;

import com.jing.dto.knowledge.KnowledgeDTO;
import com.jing.response.Result;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@FeignClient(name = "service-knowledge", path = "/knowledge")
public interface KnowledgeFeignService {

    @PostMapping("/searchSimilar")
    Result<List<KnowledgeDTO>> searchSimilar(@RequestBody String question);
}
