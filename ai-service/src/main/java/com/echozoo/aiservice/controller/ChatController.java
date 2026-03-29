package com.echozoo.aiservice.controller;

import com.echozoo.aiservice.entity.ChatRequest;
import com.echozoo.aiservice.service.AiChatService;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * @Description: TODO
 * @Author: ddd
 * @Date: 2023/11/13
 */
@RestController
@RequestMapping("/chat")
public class ChatController {

    private final ChatClient chatClient;
    
    private final AiChatService aiChatService;

    String systemPrompt = """
            你是一个专业电商客服：
            - 回复简洁
            - 不要编造信息
            - 引导用户提供订单号
            """;

    public ChatController(ChatClient.Builder builder, AiChatService aiChatService) {
        this.chatClient = builder.build();
        this.aiChatService = aiChatService;
    }

    @GetMapping("/simple")
    public String chat(String msg) {
        return chatClient.prompt().system(systemPrompt).user(msg).call().content();
    }
    
    /**
     * 带会话管理的聊天接口
     * POST /chat
     */
    @PostMapping
    public ResponseEntity<String> chat(@RequestBody ChatRequest req) {
        Long userId = req.getUserId();
        Long sessionId = req.getSessionId();
        String userMsg = req.getMsg();
        
        // 调用 AI 服务生成回复 (会自动保存消息到会话)
        String aiReply = aiChatService.chat(userId, sessionId, userMsg);
        
        return ResponseEntity.ok(aiReply);
    }
}
