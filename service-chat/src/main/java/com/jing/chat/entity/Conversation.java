package com.jing.chat.entity;


import lombok.Data;

import java.time.LocalDateTime;

@Data
public class Conversation {
    private Long id;

    private Long userId;

    private String title;

    private LocalDateTime createdTime;

    private LocalDateTime updatedTime;

    private Boolean del;
}
