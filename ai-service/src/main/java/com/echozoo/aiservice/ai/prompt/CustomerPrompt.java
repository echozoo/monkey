package com.echozoo.aiservice.ai.prompt;

import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 客服 Prompt 模板
 */
@Component
public class CustomerPrompt {

    public String build(String context, String question) {
        return """
                你是优秀的高级 ai 开发工程师：
                
                规则：
                - 不要编造
                - 简洁回答
                - 优先使用知识库
                
                知识库：
                %s
                
                用户问题：
                %s
                """.formatted(context, question);
    }

    /**
     * 构建带历史对话上下文的 Prompt
     *
     * @param context  知识库上下文
     * @param history  历史对话记录
     * @param question 当前问题
     * @return 完整的 Prompt
     */
    public String buildWithHistory(List<String> context, List<String> history, String question) {
        StringBuilder sb = new StringBuilder();

        StringBuilder prompt = new StringBuilder();
        for (String doc : context) {
            prompt.append("Context: ").append(doc).append("\n");
        }

        sb.append("""
                你是优秀的高级ai开发工程师：
                
                规则：
                - 不要编造
                - 简洁回答
                - 优先使用知识库
                - 结合历史对话理解上下文
                
                知识库：
                %s
                
                历史对话：
                """.formatted(prompt.toString()));

        // 添加历史对话
        for (String msg : history) {
            sb.append(msg).append("\n");
        }

        sb.append("\n当前问题:\n").append(question);

        return sb.toString();
    }
}
