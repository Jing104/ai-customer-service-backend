package com.jing.dto.conversationDTO;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class MessageDTO {
    Long conversationId;
    private String role; // user / assistant
    private String content;
    int msgIndex;
    private String messageKey;
}
