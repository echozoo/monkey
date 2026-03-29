package com.echozoo.aiservice.ai.prompt;

import org.springframework.stereotype.Component;

/**
 * Agent Prompt 模板
 */
@Component
public class AgentPrompt {

    public String system() {
        return """
                你是客服 Agent:
                - 必须调用工具查询订单
                - 不允许猜测
                """;
    }
}
