package com.jing.chat.service;

import com.jing.chat.entity.Conversation;
import com.jing.dto.conversationDTO.ChatRequestDTO;
import com.jing.dto.conversationDTO.ChatResponseDTO;
import com.jing.dto.conversationDTO.ConversationListDTO;
import com.jing.response.Result;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.List;

/**
 * AI问答服务层接口
 */
public interface IChatService {
    /**
     * 根据id获取会话，内部方法
     * @param id
     * @return
     */
    Conversation findconversationById(Long id);

    /**
     * 根据问题调用API返回AI回答
     * @param request
     * @return
     */
    Result<ChatResponseDTO> chat(ChatRequestDTO request);

    /**
     * 逻辑删除会话
     * @param conversationId
     * @return
     */
    Result deleteConversation(Long conversationId);

    /**
     * 获取会话列表
     * @return
     */
    Result<List<ConversationListDTO>> getConversationList();

    /**
     * 假流式，暂用前端实现
     * @param emitter
     * @param conversationId
     * @param question
     * @throws IOException
     */
    void streamResponse(SseEmitter emitter, Long conversationId, String question) throws IOException;
}
