package com.jing.dto.conversationDTO;

import lombok.Data;

@Data
public class ChatRequestDTO {
    private Long conversationId;
    private String question;
}
