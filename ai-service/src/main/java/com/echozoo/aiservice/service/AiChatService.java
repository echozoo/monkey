package com.echozoo.aiservice.service;

import com.echozoo.aiservice.ai.prompt.CustomerPrompt;
import com.echozoo.aiservice.ai.tool.OrderTool;
import com.echozoo.aiservice.entity.ChatMessage;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * AI 核心编排服务
 */
@Service
public class AiChatService {

    private final ChatClient chatClient;
    private final KnowledgeService knowledgeService;
    private final SessionService sessionService;
    private final CustomerPrompt prompt;

    public AiChatService(ChatClient.Builder builder,
            KnowledgeService knowledgeService,
            SessionService sessionService,
            CustomerPrompt prompt) {

        this.chatClient = builder.build();
        this.knowledgeService = knowledgeService;
        this.sessionService = sessionService;
        this.prompt = prompt;
    }

    /**
     * 聊天接口 (带会话管理)
     */
    public String chat(Long userId, Long sessionId, String question) {
        // 1. 查知识库
        List<String> context = knowledgeService.searchByKeyword(question, 3);

        // 2. 加载历史对话上下文
        List<String> history = loadHistoryContext(sessionId);

        // 3. 构造 Prompt(带历史对话)
        String finalPrompt = prompt.buildWithHistory(context, history, question);

        // 4. 调用 AI(带工具)
        String answer = chatClient.prompt()
                .system("你是高级开发工程师 Agent")
                .user(finalPrompt)
                .tools(new OrderTool())
                .call()
                .content();

        // 5. 保存记录到会话 (带上 userId)
        sessionService.save(sessionId, userId, "user", question);
        sessionService.save(sessionId, userId, "ai", answer);

        // 6. 如果是第一次对话，更新会话标题
        sessionService.updateSessionTitleIfFirstChat(sessionId, userId, question);

        return answer;
    }

    /**
     * 加载历史对话上下文
     *
     * @param sessionId 会话 ID
     * @return 历史对话列表 (格式："role: content")
     */
    private List<String> loadHistoryContext(Long sessionId) {
        // 获取最近 10 条历史消息作为上下文
        List<ChatMessage> messages = sessionService.getHistory(sessionId);

        // 限制历史消息数量，避免超出 token 限制
        int maxHistory = 10;
        if (messages.size() > maxHistory) {
            messages = messages.subList(messages.size() - maxHistory, messages.size());
        }

        // 转换为字符串格式
        return messages.stream()
                .map(msg -> msg.getRole() + ": " + msg.getContent())
                .toList();
    }
}
