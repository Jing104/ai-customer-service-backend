package com.jing.dto.conversationDTO;

import lombok.Data;

import java.util.List;

@Data
public class ConversationDTO {
    private Long conversationId;
    private String title;
    private List<MessageDTO> messages;
}
