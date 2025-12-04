package com.jing.chat.mapper;

import com.jing.dto.conversationDTO.ConversationListDTO;
import com.jing.chat.entity.Conversation;
import com.jing.response.Result;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;
@Mapper
public interface ConversationMapper {
    List<ConversationListDTO> getConversationList(Integer userId);
    void deleteConversation(Long conversationId);
    void addConversation(Conversation conversation);


    Conversation findConversationById(Long id);
}
