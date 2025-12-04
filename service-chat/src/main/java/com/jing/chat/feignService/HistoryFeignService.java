package com.jing.chat.feignService;

import com.jing.config.FeignTokenInterceptor;
import com.jing.dto.conversationDTO.ConversationDTO;
import com.jing.dto.conversationDTO.MessageDTO;
import com.jing.response.Result;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.List;

@FeignClient(name = "service-history",path = "/history")
public interface HistoryFeignService {
        @PostMapping("/addMessage")
        void addMessage(MessageDTO messageDTO);
        @PostMapping("/getMessages")
        Result<List<MessageDTO>> getMessagesByConversation(ConversationDTO conversationDTO);


}
// 测试类
