package com.jing.util;

import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.Map;

/**
 * 知识库向量化服务，外部写了一个python程序（数据处理的包比较方便）
 */
@Service
public class EmbeddingServiceImpl implements IEmbeddingService {
    @Override
    public float[] getEmbedding(String text) {

        String url = "http://localhost:8000/embedding";
        RestTemplate restTemplate = new RestTemplate();

        Map<String, String> request = new HashMap<>();
        request.put("text", text);
        ResponseEntity<float[]> response = restTemplate.postForEntity(url, request, float[].class);

        return response.getBody();
    }
}
