package com.jing.dto.knowledge;

import lombok.Data;

import java.time.LocalDateTime;
@Data
public class KnowledgeDTO {
    private int id;
    private int userId;
    private String title;
    private String content;
    private String embedding; // 假设是字符串类型的embedding
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    private int del;
    private Double similarity;
}
