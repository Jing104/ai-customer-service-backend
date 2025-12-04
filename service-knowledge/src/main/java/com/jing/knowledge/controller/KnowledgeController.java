package com.jing.knowledge.controller;

import com.jing.dto.knowledge.KnowledgeDTO;
import com.jing.knowledge.entity.Knowledge;
import com.jing.knowledge.service.IKnowledgeService;
import com.jing.response.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/knowledge")
public class KnowledgeController {

    @Autowired
    private IKnowledgeService knowledgeService;
    @PostMapping("/upload")
    public Result<String> uploadFile(
            @RequestParam("title") String title,
            @RequestParam("file") MultipartFile file) {
        return knowledgeService.uploadFile(title,file);
    }
    @RequestMapping("/addKnowledge")
    public Result createKnowledge(@RequestBody Knowledge knowledge) {
        knowledgeService.createKnowledge(knowledge);
        return Result.success();
    }

    @RequestMapping("/getAllKnowledges")
    public Result<List<Knowledge>> getAllKnowledges() {
        return Result.success(knowledgeService.getAllKnowledges());
    }

    @RequestMapping("/update")
    public Result updateKnowledge(@RequestBody Knowledge knowledge) {
        return knowledgeService.updateKnowledge(knowledge);
    }

    @RequestMapping("/delete")
    public Result deleteKnowledge(@RequestBody Knowledge knowledge) {
        int id = knowledge.getId();
        return knowledgeService.deleteKnowledge(id);

    }
    @RequestMapping("/searchSimilar")
    public Result<List<KnowledgeDTO>> searchSimilar(@RequestBody String question) {
        return knowledgeService.searchSimilar(question);
    }

}