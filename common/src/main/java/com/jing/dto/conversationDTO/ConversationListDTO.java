package com.jing.dto.conversationDTO;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class ConversationListDTO {
    private Long conversationId;
    private String title;
    private LocalDateTime createTime;
}
