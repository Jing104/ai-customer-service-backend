package com.jing.history.mq;

import com.jing.dto.conversationDTO.MessageDTO;
import com.jing.history.mapper.ChatMessageMapper;
import com.jing.history.service.IMessageService;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.annotation.ConsumeMode;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Service;
@Slf4j
@Component
@RocketMQMessageListener(
        topic = "chat-message-topic",
        consumerGroup = "chat-consumer-group",
        consumeMode = ConsumeMode.ORDERLY
)
public class ChatMessageConsumer implements RocketMQListener<MessageDTO> {

    @Autowired
    private IMessageService messageService;

    @Autowired
    private ChatMessageMapper chatMessageMapper;

    @Override
    public void onMessage(MessageDTO message) {
        try {
            // 幂等校验：判断 message_key 是否已存在
            if (message.getMessageKey() != null &&
                    chatMessageMapper.existsByMessageKey(message.getMessageKey())) {
                return;
            }

            messageService.addMessage(message);

        } catch (Exception e) {
            log.error("消息处理失败，messageKey=" + message.getMessageKey(), e);

        }
    }
}
