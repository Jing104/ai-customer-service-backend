package com.jing.chat.mq;

import com.jing.dto.conversationDTO.MessageDTO;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class ChatMessageProducer {
    @Autowired
    private RocketMQTemplate rocketMQTemplate;

    public void send(MessageDTO message) {
        rocketMQTemplate.syncSendOrderly("chat-message-topic", message, message.getConversationId() + "");
    }

}
