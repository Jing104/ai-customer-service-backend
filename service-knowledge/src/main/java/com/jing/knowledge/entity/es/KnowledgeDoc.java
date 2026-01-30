package com.jing.knowledge.entity.es;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.elasticsearch.annotations.Document;
import org.springframework.data.elasticsearch.annotations.Field;
import org.springframework.data.elasticsearch.annotations.FieldType;

@Data
@Document(indexName = "knowledge_index")
public class KnowledgeDoc {

    @Id
    private String id; // 对应 MySQL 的主键 ID

    @Field(type = FieldType.Integer)
    private Integer userId;

    @Field(type = FieldType.Text, analyzer = "ik_max_word", searchAnalyzer = "ik_smart")
    private String title;

    @Field(type = FieldType.Text, analyzer = "ik_max_word", searchAnalyzer = "ik_smart")
    private String content;

    // BAAI/bge-small-zh 维度为 512
    @Field(type = FieldType.Dense_Vector, dims = 512, index = true)
    private float[] embedding;
}
