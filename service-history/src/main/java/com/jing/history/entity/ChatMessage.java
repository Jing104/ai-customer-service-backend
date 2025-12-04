package com.jing.history.entity;

import lombok.Data;
/**
 * 对话消息类
 */

import java.time.LocalDateTime;

@Data
public class ChatMessage {
    private Long id;

    private Long conversationId;

    private Long userId;

    private String role; // "user" 或 "assistant"

    private String content;
    private Integer msgIndex;

    private LocalDateTime createdTime;
    private String messageKey;

    public ChatMessage() {}

    public ChatMessage(Long conversationId, Long userId, String role, String content) {
        this.conversationId = conversationId;
        this.userId = userId;
        this.role = role;
        this.content = content;
        this.createdTime = LocalDateTime.now();
    }
}
