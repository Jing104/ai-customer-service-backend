package com.jing.chat.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jing.async.AsyncRequestContextExecutor;
import com.jing.async.ContextAwareCallableWithThreadLocal;
import com.jing.chat.entity.Conversation;
import com.jing.chat.feignService.HistoryFeignService;
import com.jing.chat.feignService.KnowledgeFeignService;
import com.jing.chat.mapper.ConversationMapper;
import com.jing.chat.mq.ChatMessageProducer;
import com.jing.chat.service.IChatService;
import com.jing.dto.conversationDTO.*;

import com.jing.dto.knowledge.KnowledgeDTO;
import com.jing.response.Result;
import com.jing.util.ThreadLocalUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.DigestUtils;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;


import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.TimeUnit;

@Service
public class ChatServiceImpl implements IChatService {

    private static final Logger logger = LoggerFactory.getLogger(ChatServiceImpl.class);
    //会话Mapper
    @Autowired
    private ConversationMapper conversationMapper;
    //远程调用历史消息服务
    @Autowired
    private HistoryFeignService historyFeignService;
    //远程调用知识库服务
    @Autowired
    private KnowledgeFeignService knowledgeFeignService;
    //在配置类中注入线程池
    @Autowired
    private ExecutorService executorService;
    @Autowired
    //问答使用Redis缓存
    private RedisTemplate<String, String> redisTemplate;
    @Autowired
    private ChatMessageProducer chatMessageProducer;


    //大模型调用密钥，详细见Nacos配置
    @Value("${dashscope.api.key}")
    private String apiKey;
    //千问模型调用的API连接
    private static final String API_URL = "https://dashscope.aliyuncs.com/compatible-mode/v1/chat/completions";
    //系统prompt提示词
    private static final String SYSTEM_MESSAGE = "从现在开始，你不是通义千问，而是一个专业的客服助手,回答要严肃严谨礼貌。";

    /**
     * 通过会话ID查找会话，内部方法
     * @param id
     * @return
     */
    @Override
    public Conversation findconversationById(Long id) {
        return conversationMapper.findConversationById(id);
    }

    /**
     * 跟据历史对话、知识库获得AI回答
     * @param request
     * @return
     */
    @Override
    public Result<ChatResponseDTO> chat(ChatRequestDTO request) {
        Long conversationId = request.getConversationId();
        String question = request.getQuestion();
        Map<String, Object> claimsMap = ThreadLocalUtil.get();
        Integer userId = (Integer) claimsMap.get("id");

        try {
            // 创建新会话（如果没有）
            if (conversationId == null) {
                Conversation conversation = new Conversation();
                conversation.setUserId(userId.longValue());
                //根据第一次问题调用AI生成标题
                conversation.setTitle(generateTitleWithLLM(question));
                conversationMapper.addConversation(conversation);
                conversationId = conversation.getId();
            } else {
                Conversation exist = conversationMapper.findConversationById(conversationId);
                if (exist == null) {
                    return Result.error("会话不存在");
                }
            }

            ConversationDTO conversationDTO = new ConversationDTO();
            conversationDTO.setConversationId(conversationId);
            //使用线程池获取历史消息以及知识库
            CompletableFuture<List<MessageDTO>> historyFuture =
                    AsyncRequestContextExecutor.runAsync(() -> {
                        Result<List<MessageDTO>> mresult=historyFeignService.getMessagesByConversation(conversationDTO);
                        return mresult.getInfo();
                        }, executorService);

            CompletableFuture<List<KnowledgeDTO>> knowledgeFuture =
                    AsyncRequestContextExecutor.runAsync(() -> {
                        Result<List<KnowledgeDTO>> kresult = knowledgeFeignService.searchSimilar(question);
                        return kresult.getInfo();
                    }, executorService);

            // 聚合并获取结果
            List<MessageDTO> historyMessages;
            List<KnowledgeDTO> relatedKnowledge;

            try {
                historyMessages = historyFuture.get();
                relatedKnowledge = knowledgeFuture.get();
//                System.out.println("历史消息"+historyMessages);
//                System.out.println("知识库消息"+relatedKnowledge);
            } catch (Exception e) {
                e.printStackTrace();
                return Result.error("上下文数据获取失败：" + e.getCause().getMessage());
            }
            String cachedAnswer = getFromCache(question);
            if (cachedAnswer != null) {
                return Result.success(new ChatResponseDTO(conversationId, cachedAnswer));
            }

            //构造 messages
            List<Map<String, String>> messages = new ArrayList<>();

            //添加主 system 提示
            messages.add(new HashMap<String, String>() {{
                put("role", "system");
                put("content", SYSTEM_MESSAGE);
            }});

            //添加知识库结果
            if (relatedKnowledge != null && !relatedKnowledge.isEmpty()) {
                StringBuilder knowledgeContext = new StringBuilder();
                for (KnowledgeDTO k : relatedKnowledge) {
                    knowledgeContext.append(k.getContent()).append("\n");
                }
                messages.add(1, new HashMap<String, String>() {{
                    put("role", "system");
                    put("content", "以下是相关知识库内容：\n" + knowledgeContext.toString());
                }});
            }

            //添加历史对话记录
            if (historyMessages != null) {
                for (MessageDTO msg : historyMessages) {
                    messages.add(new HashMap<String, String>() {{
                        put("role", msg.getRole());
                        put("content", msg.getContent());
                    }});
                }
            }

            //添加当前用户问题
            messages.add(new HashMap<String, String>() {{
                put("role", "user");
                put("content", question);
            }});

            //调用大模型
            String aiReply = callLLM(messages);
            //持久化消息记得放在获取历史消息之后，不然新发的问题也会变成历史消息
            //持久化用户消息
            MessageDTO userMessage = new MessageDTO();
            userMessage.setConversationId(conversationId);
            userMessage.setRole("user");
            userMessage.setContent(question);
            //用来做幂等
            userMessage.setMessageKey(UUID.randomUUID().toString());
            //持久化AI消息
            MessageDTO aiMessage = new MessageDTO();
            aiMessage.setConversationId(conversationId);
            aiMessage.setRole("assistant");
            aiMessage.setContent(aiReply);
            //用来做幂等
            aiMessage.setMessageKey(UUID.randomUUID().toString());
            historyFeignService.addMessage(userMessage);
            historyFeignService.addMessage(aiMessage);
//            chatMessageProducer.send(userMessage);
//            chatMessageProducer.send(aiMessage);


            // 构造返回结果
            ChatResponseDTO chatResponseDTO = new ChatResponseDTO();
            chatResponseDTO.setConversationId(conversationId);
            chatResponseDTO.setContent(aiReply);
            return Result.success(chatResponseDTO);

        } catch (Exception e) {
            e.printStackTrace();
            return Result.error("对话处理失败");
        }
    }


    /**
     * 逻辑删除历史会话
     * @param conversationId
     * @return
     */
    @Override
    public Result deleteConversation(Long conversationId) {
        try{
            Conversation conversation = findconversationById(conversationId);
            if(conversation == null){
                return Result.error("会话不存在");
            }
            conversationMapper.deleteConversation(conversationId);
            return Result.success("删除成功");
        }catch (Exception e){
            e.printStackTrace();
            return Result.error("删除会话失败");
        }

    }

    /**
     * 获取用户会话列表
     * @return
     */
    @Override
    public Result<List<ConversationListDTO>> getConversationList() {
        try{
            Map<String,Object> claimsMap= ThreadLocalUtil.get();
            Integer user_id= (Integer) claimsMap.get("id");
            return Result.success(conversationMapper.getConversationList(user_id));
        }catch (Exception e){
            e.printStackTrace();
            return Result.error("获取列表失败");
        }
    }

    /**
     * 后端假流式输出，暂未实现，后续考虑用Webflux或者模型自带api实现吧，现在先用前端
     * @param emitter
     * @param conversationId
     * @param question
     * @throws IOException
     */
    @Override
    public void streamResponse(SseEmitter emitter, Long conversationId, String question) throws IOException {
        //准备请求数据（参考原有chat方法）
        ChatRequestDTO request = new ChatRequestDTO();
        request.setConversationId(conversationId);
        request.setQuestion(question);

        //获取用户ID
        Map<String, Object> claimsMap = ThreadLocalUtil.get();
        Integer userId = (Integer) claimsMap.get("id");

        //处理会话逻辑（与原有chat方法相同）
        if (conversationId == null) {
            Conversation conversation = new Conversation();
            conversation.setUserId(userId.longValue());
            conversation.setTitle("新会话");
            conversationMapper.addConversation(conversation);
            conversationId = conversation.getId();
        } else {
            Conversation exist = conversationMapper.findConversationById(conversationId);
            if (exist == null) {
                emitter.send(SseEmitter.event().name("error").data("会话不存在"));
                emitter.complete();
                return;
            }
        }

        //获取历史消息
        ConversationDTO conversationDTO = new ConversationDTO();
        conversationDTO.setConversationId(conversationId);
        List<MessageDTO> historyMessages = historyFeignService.getMessagesByConversation(conversationDTO).getInfo();

        //构建messages列表
        List<Map<String, String>> messages = new ArrayList<>();
        messages.add(new HashMap<String, String>() {{
            put("role", "system");
            put("content", SYSTEM_MESSAGE);
        }});

        for (MessageDTO msg : historyMessages) {
            messages.add(new HashMap<String, String>() {{
                put("role", msg.getRole());
                put("content", msg.getContent());
            }});
        }

        messages.add(new HashMap<String, String>() {{
            put("role", "user");
            put("content", question);
        }});

        //保存用户消息
        MessageDTO userMessage = new MessageDTO();
        userMessage.setConversationId(conversationId);
        userMessage.setRole("user");
        userMessage.setContent(question);
        historyFeignService.addMessage(userMessage);

        //模拟流式调用LLM
        String fullResponse = callLLM(messages); // 假设这是完整响应

        //流式发送响应（模拟逐字输出）
        Random random = new Random();
        int chunkSize = random.nextInt(3) + 1; // 每次发送1-3个字符

        for (int i = 0; i < fullResponse.length(); i += chunkSize) {
            int end = Math.min(i + chunkSize, fullResponse.length());
            String chunk = fullResponse.substring(i, end);

            ChatResponseDTO responseChunk = new ChatResponseDTO();
            responseChunk.setConversationId(conversationId);
            responseChunk.setContent(chunk);

            emitter.send(SseEmitter.event()
                    .name("message")
                    .data(responseChunk));

            try {
                Thread.sleep(random.nextInt(100));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }

        MessageDTO aiMessage = new MessageDTO();
        aiMessage.setConversationId(conversationId);
        aiMessage.setRole("assistant");
        aiMessage.setContent(fullResponse);
        historyFeignService.addMessage(aiMessage);
        emitter.send(SseEmitter.event()
                .name("complete")
                .data("[DONE]"));

        emitter.complete();
    }

    /**
     * 调用一次AI生成新对话标题
     * @param question
     * @return
     */
    private String generateTitleWithLLM(String question) {
        List<Map<String, String>> messages = new ArrayList<>();

        Map<String, String> sysPrompt = new HashMap<>();
        sysPrompt.put("role", "system");
        sysPrompt.put("content", "你是一个标题助手，请根据用户的问题内容生成一个简洁明了的中文标题（不超过10个字）");

        Map<String, String> userPrompt = new HashMap<>();
        userPrompt.put("role", "user");
        userPrompt.put("content", "问题内容：" + question);

        messages.add(sysPrompt);
        messages.add(userPrompt);

        try {
            return callLLM(messages).trim();
        } catch (Exception e) {
            return question.length() > 15 ? question.substring(0, 15) + "..." : question;
        }
    }

    /**
     * 从缓存获得问答
     * @param question
     * @return
     */
    private String getFromCache(String question) {
        return redisTemplate.opsForValue().get("ask:chat:" + DigestUtils.md5DigestAsHex(question.getBytes()));
    }

    /**
     * 保存问答到redis
     * @param question
     * @param answer
     */
    private void saveToCache(String question, String answer) {
        redisTemplate.opsForValue().set("ask:chat:" + DigestUtils.md5DigestAsHex(question.getBytes()), answer, 12, TimeUnit.HOURS);
    }

    /**
     * 根据message调用模型API
     * @param messages
     * @return
     */
    private String callLLM(List<Map<String, String>> messages)
    {
        try {
            if (apiKey == null || apiKey.trim().isEmpty()) {
                throw new RuntimeException("DashScope API key 未配置");
            }

            Map<String, Object> request = new HashMap<>();
            request.put("model", "qwen-plus");
            request.put("messages", messages);
            URL url = new URL(API_URL);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setRequestProperty("Authorization", "Bearer " + apiKey);
            conn.setDoOutput(true);
            ObjectMapper mapper = new ObjectMapper();
            String jsonRequest = mapper.writeValueAsString(request);

            try (OutputStream os = conn.getOutputStream()) {
                os.write(jsonRequest.getBytes(StandardCharsets.UTF_8));
            }

            int responseCode = conn.getResponseCode();

            InputStream inputStream = responseCode == 200 ? conn.getInputStream() : conn.getErrorStream();
            StringBuilder responseBuilder = new StringBuilder();
            try (BufferedReader br = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
                String line;
                while ((line = br.readLine()) != null) {
                    responseBuilder.append(line.trim());
                }
            }

            String responseBody = responseBuilder.toString();

            if (responseCode != 200) {
                logger.error("DashScope 接口错误响应: {}", responseBody);
                return "AI服务错误：" + responseBody;
            }

            JsonNode root = mapper.readTree(responseBody);
            String content = root.path("choices").get(0).path("message").path("content").asText();

            content = content.replace("\\n", "\n").trim();
            return content;

        } catch (Exception e) {
            logger.error("调用 DashScope 接口失败", e);
            return "AI 服务异常：" + e.getMessage();
        }
    }




}
