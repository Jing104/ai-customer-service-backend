package com.jing.chat.controller;
import com.jing.async.AsyncRequestContextExecutor;
import com.jing.dto.conversationDTO.ChatRequestDTO;
import com.jing.dto.conversationDTO.ChatResponseDTO;
import com.jing.dto.conversationDTO.ConversationDTO;
import com.jing.dto.conversationDTO.ConversationListDTO;
import com.jing.response.Result;
import com.jing.chat.service.IChatService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@RestController
@RequestMapping("/chat")
public class ChatController {

    @Autowired
    private IChatService chatService;
    private final ExecutorService sseExecutor = Executors.newCachedThreadPool();
    /**
     * 提问入口（新建会话）
     */
    @RequestMapping("/ask")
    public Result<ChatResponseDTO> ask(@RequestBody ChatRequestDTO requestDTO) {
        return chatService.chat(requestDTO);
    }



    /**
     * 获取会话列表
     */
    @RequestMapping("/conversation/list")
    public Result<List<ConversationListDTO>> listConversations() {
        return chatService.getConversationList();
    }

    /**
     * 删除会话（逻辑删除）
     */
    @RequestMapping("/conversation/delete")
    public Result deleteConversation(@RequestBody ConversationDTO conversationDTO) {
        long conversationId = conversationDTO.getConversationId();
        return chatService.deleteConversation(conversationId);
    }
    @RequestMapping("/ask/stream")
    public SseEmitter askStream(@RequestBody ChatRequestDTO requestDTO) {
        Long conversationId = requestDTO.getConversationId();
        String question = requestDTO.getQuestion();
        //设置超时时间
        SseEmitter emitter = new SseEmitter(60 * 1000L);
        // 异步处理流式输出，使用 AsyncRequestContextExecutor 传递上下文
        AsyncRequestContextExecutor.runAsync(() -> {
            try {
                // 模拟流式输出
                chatService.streamResponse(emitter, conversationId, question);
            } catch (Exception e) {
                emitter.completeWithError(e);
            }
            return null;
        }, sseExecutor);
        return emitter;
    }
}
