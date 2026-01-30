package com.jing.knowledge;

import com.jing.knowledge.entity.Knowledge;
import com.jing.knowledge.entity.es.KnowledgeDoc;
import com.jing.knowledge.mapper.KnowledgeMapper;
import com.jing.knowledge.repository.KnowledgeEsRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.ArrayList;
import java.util.List;

@SpringBootTest
public class EsDataSyncTest {

    @Autowired
    private KnowledgeMapper knowledgeMapper;

    @Autowired
    private KnowledgeEsRepository knowledgeEsRepository;

    @Test
    public void syncAllDataToEs() {
        System.out.println("开始全量同步 MySQL 数据到 Elasticsearch...");

        // 1. 获取 MySQL 中所有数据
        List<Knowledge> allKnowledge = knowledgeMapper.selectAll();
        System.out.println("MySQL 中共查询到 " + allKnowledge.size() + " 条记录");

        if (allKnowledge.isEmpty()) {
            System.out.println("没有数据需要同步。");
            return;
        }

        // 2. 转换并准备数据
        List<KnowledgeDoc> docs = new ArrayList<>();
        int successCount = 0;
        int failCount = 0;

        for (Knowledge k : allKnowledge) {
            try {
                KnowledgeDoc doc = new KnowledgeDoc();
                doc.setId(String.valueOf(k.getId()));
                doc.setUserId(k.getUserId());
                doc.setTitle(k.getTitle());
                doc.setContent(k.getContent());

                // 解析向量
                String embeddingStr = k.getEmbedding();
                if (embeddingStr != null && !embeddingStr.isEmpty()) {
                    String[] parts = embeddingStr.split(",");
                    float[] vec = new float[parts.length];
                    for (int i = 0; i < parts.length; i++) {
                        vec[i] = Float.parseFloat(parts[i]);
                    }
                    doc.setEmbedding(vec);
                }

                docs.add(doc);
                successCount++;
            } catch (Exception e) {
                System.err.println("处理 ID 为 " + k.getId() + " 的数据时出错: " + e.getMessage());
                failCount++;
            }
        }

        // 3. 批量写入 ES
        if (!docs.isEmpty()) {
            knowledgeEsRepository.saveAll(docs);
        }

        System.out.println("同步完成！");
        System.out.println("成功同步: " + successCount + " 条");
        System.out.println("失败/跳过: " + failCount + " 条");
    }
}
