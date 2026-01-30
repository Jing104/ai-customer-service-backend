package com.jing.knowledge.repository;

import com.jing.knowledge.entity.es.KnowledgeDoc;
import org.springframework.data.elasticsearch.repository.ElasticsearchRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface KnowledgeEsRepository extends ElasticsearchRepository<KnowledgeDoc, String> {
    List<KnowledgeDoc> findByUserId(Integer userId);
}
