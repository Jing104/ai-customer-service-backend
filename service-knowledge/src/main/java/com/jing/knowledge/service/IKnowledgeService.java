package com.jing.knowledge.service;

import com.jing.dto.knowledge.KnowledgeDTO;
import com.jing.knowledge.entity.Knowledge;
import com.jing.response.Result;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface IKnowledgeService {
    Result createKnowledge(Knowledge knowledge);
    Knowledge getKnowledgeById(Integer id);
    List<Knowledge> getAllKnowledges();
    Result updateKnowledge(Knowledge knowledge);
    Result deleteKnowledge(Integer id);
    Result<String> uploadFile(String title, MultipartFile file);
    Result<List<KnowledgeDTO>> searchSimilar(String question);

}