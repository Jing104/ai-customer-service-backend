package com.jing.knowledge.service.impl;

import com.jing.async.AsyncRequestContextExecutor;
import com.jing.dto.knowledge.KnowledgeDTO;
import com.jing.knowledge.entity.Knowledge;
import com.jing.knowledge.entity.es.KnowledgeDoc;
import com.jing.knowledge.mapper.KnowledgeMapper;
import com.jing.knowledge.repository.KnowledgeEsRepository;
import com.jing.knowledge.service.IKnowledgeService;
import com.jing.response.Result;
import com.jing.util.IEmbeddingService;
import com.jing.util.ThreadLocalUtil;
import org.elasticsearch.common.lucene.search.function.CombineFunction;
import org.elasticsearch.index.query.BoolQueryBuilder;
import org.elasticsearch.index.query.QueryBuilders;
import org.elasticsearch.index.query.functionscore.ScoreFunctionBuilders;
import org.elasticsearch.script.Script;
import org.elasticsearch.script.ScriptType;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.data.elasticsearch.core.query.NativeSearchQuery;
import org.springframework.data.elasticsearch.core.query.NativeSearchQueryBuilder;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class KnowledgeServiceImpl implements IKnowledgeService {

    @Autowired
    private KnowledgeMapper knowledgeMapper;
    @Autowired
    private IEmbeddingService embeddingService;
    @Autowired
    private KnowledgeEsRepository knowledgeEsRepository;
    @Autowired
    private ElasticsearchOperations elasticsearchOperations;
    private void syncToEs(Knowledge knowledge, float[] embedding) {
        KnowledgeDoc doc = new KnowledgeDoc();
        doc.setId(String.valueOf(knowledge.getId()));
        doc.setUserId(knowledge.getUserId());
        doc.setTitle(knowledge.getTitle());
        doc.setContent(knowledge.getContent());
        doc.setEmbedding(embedding);
        knowledgeEsRepository.save(doc);
    }

    @Override
    public Result createKnowledge(Knowledge knowledge) {
        Map<String, Object> claimsMap = ThreadLocalUtil.get();
        Integer userId = (Integer) claimsMap.get("id");
        knowledge.setUserId(userId);
        String content = knowledge.getContent();
        if (content.trim().isEmpty()) {
            return Result.error("内容为空");
        }

        // 向量化内容
        float[] embedding = embeddingService.getEmbedding(content);
        if (embedding == null || embedding.length == 0) {
            return Result.error("向量生成失败");
        }

        // 转成 CSV 字符串存 MySQL
        StringBuilder embeddingBuilder = new StringBuilder();
        for (int i = 0; i < embedding.length; i++) {
            embeddingBuilder.append(embedding[i]);
            if (i < embedding.length - 1) {
                embeddingBuilder.append(",");
            }
        }
        String embeddingStr = embeddingBuilder.toString();
        knowledge.setEmbedding(embeddingStr);
        
        // 1. 存 MySQL
        knowledgeMapper.insertKnowledge(knowledge);
        
        // 2. 同步存 ES
        syncToEs(knowledge, embedding);
        
        return Result.success();
    }
    
    // ... getKnowledgeById ... getAllKnowledges ... (keeping existing read methods for now)

    @Override
    public Knowledge getKnowledgeById(Integer id) {
        return knowledgeMapper.selectById(id);
    }

    @Override
    public List<Knowledge> getAllKnowledges() {
        Map<String, Object> claimsMap = ThreadLocalUtil.get();
        Integer userId = (Integer) claimsMap.get("id");
        return knowledgeMapper.selectAllByUserId(userId);
    }

    @Override
    public Result updateKnowledge(Knowledge knowledge) {
        String content = knowledge.getContent();
        if (content.trim().isEmpty()) {
            return Result.error("内容为空");
        }

        // 向量化内容
        float[] embedding = embeddingService.getEmbedding(content);
        if (embedding == null || embedding.length == 0) {
            return Result.error("向量生成失败");
        }

        // 转成 CSV 字符串
        StringBuilder embeddingBuilder = new StringBuilder();
        for (int i = 0; i < embedding.length; i++) {
            embeddingBuilder.append(embedding[i]);
            if (i < embedding.length - 1) {
                embeddingBuilder.append(",");
            }
        }
        String embeddingStr = embeddingBuilder.toString();
        knowledge.setEmbedding(embeddingStr);
        
        // 1. 更新 MySQL
        knowledgeMapper.updateKnowledge(knowledge);
        
        // 2. 同步更新 ES
        syncToEs(knowledge, embedding);
        
        return Result.success();
    }

    @Override
    public Result deleteKnowledge(Integer id) {
        // 1. 删 MySQL
        knowledgeMapper.deleteKnowledge(id);
        // 2. 删 ES
        knowledgeEsRepository.deleteById(String.valueOf(id));
        return Result.success();
    }

    @Override
    public Result<String> uploadFile(String title, MultipartFile file) {
        BufferedReader reader = null;
        try {
            // 获取当前用户ID
            Map<String, Object> claimsMap = ThreadLocalUtil.get();
            Integer userId = (Integer) claimsMap.get("id");
            reader = new BufferedReader(new InputStreamReader(file.getInputStream()));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line).append("\n");
            }
            String content = sb.toString().trim();
            if (content.trim().isEmpty()) {
                return Result.error("文件内容为空，请上传有内容的文件");
            }

            // 向量化内容
            float[] embedding = embeddingService.getEmbedding(content);
            if (embedding == null || embedding.length == 0) {
                return Result.error("向量生成失败");
            }

            // 转成 CSV 字符串
            StringBuilder embeddingBuilder = new StringBuilder();
            for (int i = 0; i < embedding.length; i++) {
                embeddingBuilder.append(embedding[i]);
                if (i < embedding.length - 1) {
                    embeddingBuilder.append(",");
                }
            }
            String embeddingStr = embeddingBuilder.toString();

            // 构建实体类
            Knowledge knowledge = new Knowledge();
            knowledge.setTitle(title);
            knowledge.setContent(content);
            knowledge.setUserId(userId);
            knowledge.setCreateTime(LocalDateTime.now());
            knowledge.setUpdateTime(LocalDateTime.now());
            knowledge.setDel(0);
            knowledge.setEmbedding(embeddingStr);

            // 1. 插入 MySQL
            knowledgeMapper.insertKnowledge(knowledge);
            
            // 2. 同步 ES
            syncToEs(knowledge, embedding);

            return Result.success();
        } catch (IOException e) {
            e.printStackTrace();
            return Result.error("上传知识库失败");
        } catch (Exception e) {
            e.printStackTrace();
            return Result.error("未知错误");
        } finally {
            // 确保 reader 被关闭
            if (reader != null) {
                try {
                    reader.close();
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
        }
    }
    @Autowired
    private java.util.concurrent.ExecutorService executorService;

    @Override
    public Result<List<KnowledgeDTO>> searchSimilar(String question) {
        float[] questionVec = embeddingService.getEmbedding(question);
        if (questionVec == null) {
            return Result.error("embedding 生成失败");
        }

        // 获取当前用户ID
        Map<String, Object> claimsMap = ThreadLocalUtil.get();
        Integer userId = (Integer) claimsMap.get("id");
        // 需要在主线程获取，传给异步线程，因为 ThreadLocal 在异步线程会失效
        // 或者使用 TransmittableThreadLocal (但在本项目中简单传值即可)
        
        // 常量定义
        int RRF_K = 60;
        int TOP_K_CANDIDATES = 10; // 单路召回数量，取多一点以便融合

        // 1. 任务A：文本检索 (Text Search)
        java.util.concurrent.CompletableFuture<SearchHits<KnowledgeDoc>> textSearchFuture = AsyncRequestContextExecutor.runAsync(() -> {
            BoolQueryBuilder boolQuery = QueryBuilders.boolQuery();
            boolQuery.filter(QueryBuilders.termQuery("userId", userId)); // 用户隔离
            boolQuery.must(QueryBuilders.multiMatchQuery(question, "title", "content")
                    .analyzer("ik_smart")); // 纯文本匹配

            NativeSearchQuery query = new NativeSearchQueryBuilder()
                    .withQuery(boolQuery)
                    .withPageable(org.springframework.data.domain.PageRequest.of(0, TOP_K_CANDIDATES))
                    .build();
            return elasticsearchOperations.search(query, KnowledgeDoc.class);
        }, executorService);

        // 2. 任务B：向量检索 (Vector Search)
        java.util.concurrent.CompletableFuture<SearchHits<KnowledgeDoc>> vectorSearchFuture = AsyncRequestContextExecutor.runAsync(() -> {
            Map<String, Object> params = new HashMap<>();
            params.put("query_vector", questionVec);
            Script script = new Script(
                    ScriptType.INLINE, "painless",
                    "cosineSimilarity(params.query_vector, 'embedding') + 1.0", params
            );

            BoolQueryBuilder boolQuery = QueryBuilders.boolQuery();
            boolQuery.filter(QueryBuilders.termQuery("userId", userId)); // 用户隔离

            NativeSearchQuery query = new NativeSearchQueryBuilder()
                    .withQuery(QueryBuilders.scriptScoreQuery(boolQuery, script))
                    .withPageable(org.springframework.data.domain.PageRequest.of(0, TOP_K_CANDIDATES))
                    .build();
            return elasticsearchOperations.search(query, KnowledgeDoc.class);
        }, executorService);

        try {
            // 3. 等待并行任务完成
            java.util.concurrent.CompletableFuture.allOf(textSearchFuture, vectorSearchFuture).join();
            SearchHits<KnowledgeDoc> textHits = textSearchFuture.get();
            SearchHits<KnowledgeDoc> vectorHits = vectorSearchFuture.get();

            // 4. RRF 融合逻辑
            Map<String, Double> rrfScoreMap = new HashMap<>();
            Map<String, KnowledgeDoc> docDetailMap = new HashMap<>();

            // 处理文本结果
            int rank = 1;
            for (org.springframework.data.elasticsearch.core.SearchHit<KnowledgeDoc> hit : textHits) {
                String docId = hit.getContent().getId();
                docDetailMap.putIfAbsent(docId, hit.getContent());
                double score = 1.0 / (RRF_K + rank);
                rrfScoreMap.merge(docId, score, Double::sum);
                rank++;
            }

            // 处理向量结果
            rank = 1;
            for (org.springframework.data.elasticsearch.core.SearchHit<KnowledgeDoc> hit : vectorHits) {
                String docId = hit.getContent().getId();
                docDetailMap.putIfAbsent(docId, hit.getContent());
                double score = 1.0 / (RRF_K + rank);
                rrfScoreMap.merge(docId, score, Double::sum);
                rank++;
            }

            // 5. 排序并取 Top 3
            List<KnowledgeDTO> result = rrfScoreMap.entrySet().stream()
                    .sorted(Map.Entry.<String, Double>comparingByValue().reversed()) // 分数降序
                    .limit(3) // 最终只取 Top 3
                    .map(entry -> {
                        KnowledgeDoc doc = docDetailMap.get(entry.getKey());
                        KnowledgeDTO dto = new KnowledgeDTO();
                        dto.setId(Integer.valueOf(doc.getId()));
                        dto.setUserId(doc.getUserId());
                        dto.setTitle(doc.getTitle());
                        dto.setContent(doc.getContent());
                        
                        // 还原 CSV (可选)
                        if (doc.getEmbedding() != null) {
                            StringBuilder sb = new StringBuilder();
                            for (int i = 0; i < doc.getEmbedding().length; i++) {
                                sb.append(doc.getEmbedding()[i]);
                                if (i < doc.getEmbedding().length - 1) sb.append(",");
                            }
                            dto.setEmbedding(sb.toString());
                        }
                        // 设置 RRF 分数作为相似度展示
                        dto.setSimilarity(entry.getValue()); 
                        return dto;
                    })
                    .collect(Collectors.toList());

            return Result.success(result);

        } catch (Exception e) {
            e.printStackTrace();
            return Result.error("检索服务异常: " + e.getMessage());
        }
    }

    // 移除废弃的辅助方法
    /*
    private float[] parseVector(String embedding) { ... }
    private double cosineSimilarity(float[] v1, float[] v2) { ... }
    */


}