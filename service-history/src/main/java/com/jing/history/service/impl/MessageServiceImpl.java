package com.jing.history.service.impl;

import com.jing.dto.conversationDTO.MessageDTO;
import com.jing.history.entity.ChatMessage;
import com.jing.history.mapper.ChatMessageMapper;
import com.jing.history.service.IMessageService;
import com.jing.response.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
@Service
public class MessageServiceImpl implements IMessageService {
    @Autowired
    private ChatMessageMapper chatMessageMapper;
    @Override
    public List<MessageDTO> getMessagesByConversation(Long conversationId) {
        try{
            return chatMessageMapper.getMessagesByConversation(conversationId);
        }catch (Exception e){
            e.printStackTrace();
            return null;
        }
    }

    @Override
    public void addMessage(MessageDTO messageDTO) {
        if (messageDTO.getConversationId() == null) {
            System.out.println("会话id为空，不能添加消息");
            return;
        }

        // 获取当前会话最大 msg_index
        Integer maxIndex = chatMessageMapper.getMaxMsgIndex(messageDTO.getConversationId());
        int newIndex = (maxIndex == null ? -1 : maxIndex) + 1;

        ChatMessage chatMessage = new ChatMessage();
        chatMessage.setConversationId(messageDTO.getConversationId());
        chatMessage.setRole(messageDTO.getRole());
        chatMessage.setContent(messageDTO.getContent());
        chatMessage.setMsgIndex(newIndex);
        //用来做幂等
        chatMessage.setMessageKey(messageDTO.getMessageKey());
        System.out.println("准备插入消息：" + chatMessage);

        chatMessageMapper.addMessage(chatMessage);
    }
}
