package com.jing.history.mapper;

import com.jing.dto.conversationDTO.MessageDTO;
import com.jing.history.entity.ChatMessage;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ChatMessageMapper {
     List<MessageDTO> getMessagesByConversation(Long conversationId);

     void addMessage(ChatMessage chatMessage);

     Integer getMaxMsgIndex(Long conversationId);

     boolean existsByMessageKey(@Param("messageKey") String messageKey);
}
