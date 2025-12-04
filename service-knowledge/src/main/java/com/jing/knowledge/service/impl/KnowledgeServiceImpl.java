package com.jing.knowledge.service.impl;

import com.jing.dto.knowledge.KnowledgeDTO;
import com.jing.knowledge.entity.Knowledge;
import com.jing.knowledge.mapper.KnowledgeMapper;
import com.jing.knowledge.service.IKnowledgeService;
import com.jing.response.Result;
import com.jing.util.EmbeddingServiceImpl;
import com.jing.util.IEmbeddingService;
import com.jing.util.ThreadLocalUtil;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class KnowledgeServiceImpl implements IKnowledgeService {

    @Autowired
    private KnowledgeMapper knowledgeMapper;
    @Autowired
    private IEmbeddingService embeddingService;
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
        knowledgeMapper.insertKnowledge(knowledge);
        return Result.success();
    }

    @Override
    public Knowledge getKnowledgeById(Integer id) {
        return knowledgeMapper.selectById(id);
    }

    @Override
    public List<Knowledge> getAllKnowledges() {
        Map<String, Object> claimsMap = ThreadLocalUtil.get();
        Integer userId = (Integer) claimsMap.get("id");
        return knowledgeMapper.selectAllByUserId(userId);
//        return knowledgeMapper.selectAll();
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
        knowledgeMapper.updateKnowledge(knowledge);
        return Result.success();
    }

    @Override
    public Result deleteKnowledge(Integer id) {
        knowledgeMapper.deleteKnowledge(id);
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

            // 插入数据库
            knowledgeMapper.insertKnowledge(knowledge);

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
        Map<String, Object> claimsMap = ThreadLocalUtil.get();
        Integer userId = (Integer) claimsMap.get("id");
        List<Knowledge> all = knowledgeMapper.selectAllByUserId(userId);

        List<KnowledgeDTO> sorted = all.stream()
                .filter(k -> k.getEmbedding() != null)
                .map(k -> {
                    float[] vec = parseVector(k.getEmbedding());
                    double sim = cosineSimilarity(questionVec, vec);
                    KnowledgeDTO dto = new KnowledgeDTO();
                    dto.setId(k.getId());
                    dto.setUserId(k.getUserId());
                    dto.setTitle(k.getTitle());
                    dto.setContent(k.getContent());
                    dto.setEmbedding(k.getEmbedding());
                    dto.setCreateTime(k.getCreateTime());
                    dto.setUpdateTime(k.getUpdateTime());
                    dto.setSimilarity(sim);
                    return dto;
                })
                .sorted((a, b) -> Double.compare(b.getSimilarity(), a.getSimilarity()))
                .limit(3)
                .collect(Collectors.toList());

        return Result.success(sorted);
    }

    private float[] parseVector(String embedding) {
        String[] parts = embedding.split(",");
        float[] vec = new float[parts.length];
        for (int i = 0; i < parts.length; i++) {
            vec[i] = Float.parseFloat(parts[i]);
        }
        return vec;
    }

    private double cosineSimilarity(float[] v1, float[] v2) {
        double dot = 0, norm1 = 0, norm2 = 0;
        for (int i = 0; i < v1.length; i++) {
            dot += v1[i] * v2[i];
            norm1 += v1[i] * v1[i];
            norm2 += v2[i] * v2[i];
        }
        return dot / (Math.sqrt(norm1) * Math.sqrt(norm2));
    }


}