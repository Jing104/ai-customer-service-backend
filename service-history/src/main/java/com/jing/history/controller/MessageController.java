package com.jing.history.controller;

import com.jing.dto.conversationDTO.ConversationDTO;
import com.jing.dto.conversationDTO.MessageDTO;
import com.jing.history.service.IMessageService;
import com.jing.response.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 历史消息控制层
 */
@RestController
@RequestMapping("history")
public class MessageController {
    @Autowired
    private IMessageService messageService;

    /**
     * 消息持久化
     * @param messageDTO
     */
    @RequestMapping("addMessage")
    public void addMessage(@RequestBody MessageDTO messageDTO){
        System.out.println(messageDTO);
        messageService.addMessage(messageDTO);
    }

    /**
     * 获取会话的历史消息
     * @param conversationDTO
     * @return
     */
    @RequestMapping("getMessages")
    public Result<List<MessageDTO>> getMessagesByConversation(@RequestBody ConversationDTO conversationDTO){
        long conversationId = conversationDTO.getConversationId();
        return Result.success(messageService.getMessagesByConversation(conversationId));
    }

    /**
     *
     * @param conversationDTO
     * @return
     */
    @RequestMapping("getMessagesList")
    public List<MessageDTO> getMessages(@RequestBody ConversationDTO conversationDTO){
        long conversationId = conversationDTO.getConversationId();
        return messageService.getMessagesByConversation(conversationId);
    }
}
