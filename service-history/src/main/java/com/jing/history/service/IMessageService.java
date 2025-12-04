package com.jing.history.service;

import com.jing.dto.conversationDTO.MessageDTO;
import com.jing.history.entity.ChatMessage;
import com.jing.response.Result;

import java.util.List;

public interface IMessageService {
    List<MessageDTO> getMessagesByConversation(Long conversationId);
    void addMessage(MessageDTO chatMessage);
}
