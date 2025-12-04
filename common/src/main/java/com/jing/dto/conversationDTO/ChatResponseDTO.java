package com.jing.dto.conversationDTO;

import lombok.Data;

@Data
public class ChatResponseDTO {
    private Long conversationId;
    private String content;

    public ChatResponseDTO(Long conversationId, String cachedAnswer) {
        this.conversationId=conversationId;
        this.content=cachedAnswer;
    }

    public ChatResponseDTO() {

    }
}
