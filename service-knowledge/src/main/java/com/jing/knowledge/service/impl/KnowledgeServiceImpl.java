package com.jing.knowledge.service.impl;

import com.jing.dto.knowledge.KnowledgeDTO;
import com.jing.knowledge.entity.Knowledge;
import com.jing.knowledge.entity.es.KnowledgeDoc;
import com.jing.knowledge.mapper.KnowledgeMapper;
import com.jing.knowledge.repository.KnowledgeEsRepository;
import com.jing.knowledge.service.IKnowledgeService;
import com.jing.response.Result;
import com.jing.util.IEmbeddingService;
import com.jing.util.ThreadLocalUtil;
import org.elasticsearch.index.query.QueryBuilders;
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
    @Override
    public Result<List<KnowledgeDTO>> searchSimilar(String question) {
        float[] questionVec = embeddingService.getEmbedding(question);
        if (questionVec == null) {
            return Result.error("embedding 生成失败");
        }

        // 构造 ES 查询：计算余弦相似度
        // cosineSimilarity(params.query_vector, 'embedding') + 1.0
        // 加 1.0 是防止出现负数导致报错 (cosine 范围 -1 到 1)
        Map<String, Object> params = new HashMap<>();
        params.put("query_vector", questionVec);

        Script script = new Script(
                ScriptType.INLINE,
                "painless",
                "cosineSimilarity(params.query_vector, 'embedding') + 1.0",
                params
        );

        // 构建查询：所有文档参与打分
        NativeSearchQuery query = new NativeSearchQueryBuilder()
                .withQuery(QueryBuilders.scriptScoreQuery(QueryBuilders.matchAllQuery(), script))
                .withPageable(org.springframework.data.domain.PageRequest.of(0, 3)) // Top 3
                .build();

        SearchHits<KnowledgeDoc> hits = elasticsearchOperations.search(query, KnowledgeDoc.class);

        List<KnowledgeDTO> result = hits.getSearchHits().stream().map(hit -> {
            KnowledgeDoc doc = hit.getContent();
            KnowledgeDTO dto = new KnowledgeDTO();
            dto.setId(Integer.valueOf(doc.getId()));
            dto.setUserId(doc.getUserId());
            dto.setTitle(doc.getTitle());
            dto.setContent(doc.getContent());
            // 还原 CSV 格式的 embedding 用于兼容前端或其他逻辑（可选）
            if (doc.getEmbedding() != null) {
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < doc.getEmbedding().length; i++) {
                    sb.append(doc.getEmbedding()[i]);
                    if (i < doc.getEmbedding().length - 1) sb.append(",");
                }
                dto.setEmbedding(sb.toString());
            }
            // 相似度分数还原 (减去 1.0)
            dto.setSimilarity(hit.getScore() - 1.0);
            return dto;
        }).collect(Collectors.toList());

        return Result.success(result);
    }

    // 移除废弃的辅助方法
    /*
    private float[] parseVector(String embedding) { ... }
    private double cosineSimilarity(float[] v1, float[] v2) { ... }
    */


}