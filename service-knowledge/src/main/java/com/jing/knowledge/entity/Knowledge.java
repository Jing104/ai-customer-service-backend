package com.jing.knowledge.entity;

import lombok.Data;

import java.time.LocalDateTime;
@Data
public class Knowledge {
    private int id;
    private int userId;
    private String title;
    private String content;
    private String embedding; // 假设是字符串类型的embedding
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    private int del;
}
