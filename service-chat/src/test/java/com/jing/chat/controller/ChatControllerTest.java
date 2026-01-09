package com.jing.chat.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.jing.chat.service.IChatService;
import com.jing.dto.conversationDTO.ChatRequestDTO;
import com.jing.dto.conversationDTO.ChatResponseDTO;
import com.jing.dto.conversationDTO.ConversationDTO;
import com.jing.dto.conversationDTO.ConversationListDTO;
import com.jing.interceptors.LoginInterceptor;
import com.jing.response.Result;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.ArrayList;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// 只扫描 ChatController 相关的 Bean，速度快
@WebMvcTest(ChatController.class)
public class ChatControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private IChatService chatService; // 模拟 Service 层
    @MockBean
    private StringRedisTemplate stringRedisTemplate;

    @Autowired
    private ObjectMapper objectMapper; // 用于将对象转为 JSON 字符串
    @MockBean
    private LoginInterceptor loginInterceptor; // Mock 拦截器本身

    @BeforeEach
    void setUp() throws Exception {
        // 让拦截器的 preHandle 永远返回 true (即放行)
        Mockito.when(loginInterceptor.preHandle(any(), any(), any()))
                .thenReturn(true);
    }
    @Test
    @DisplayName("测试提问接口 - 成功")
    void testAskSuccess() throws Exception {
        // 1. 准备请求数据
        ChatRequestDTO requestDTO = new ChatRequestDTO();
        requestDTO.setQuestion("你好");

        // 2. 准备模拟返回值
        ChatResponseDTO responseDTO = new ChatResponseDTO();
        responseDTO.setContent("我是 AI 助手");
        Result<ChatResponseDTO> expectedResult = Result.success(responseDTO);

        // 3. 打桩：当调用 chatService.chat 时，返回我们准备好的数据
        Mockito.when(chatService.chat(any(ChatRequestDTO.class)))
                .thenReturn(expectedResult);

        // 4. 执行请求并断言
        mockMvc.perform(post("/chat/ask")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestDTO))) // 转 JSON
                .andExpect(status().isOk()) // HTTP 200
                .andExpect(jsonPath("$.code").value(0)) // 断言 Result 中的 code
                .andExpect(jsonPath("$.info.answer").value("我是 AI 助手"));
    }

    @Test
    @DisplayName("测试获取会话列表")
    void testListConversations() throws Exception {
        // 1. 准备数据
        List<ConversationListDTO> list = new ArrayList<>();
        ConversationListDTO dto = new ConversationListDTO();
        dto.setConversationId(1001L);
        list.add(dto);

        // 2. 打桩
        Mockito.when(chatService.getConversationList())
                .thenReturn(Result.success(list));

        // 3. 执行
        mockMvc.perform(get("/chat/conversation/list"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info[0].conversationId").value(1001));
    }

    @Test
    @DisplayName("测试删除会话")
    void testDeleteConversation() throws Exception {
        ConversationDTO deleteDTO = new ConversationDTO();
        deleteDTO.setConversationId(1001L);

        Mockito.when(chatService.deleteConversation(1001L))
                .thenReturn(Result.success("删除成功"));

        mockMvc.perform(post("/chat/conversation/delete")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(deleteDTO)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info").value("删除成功"));
    }
}