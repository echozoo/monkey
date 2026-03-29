package com.echozoo.aiservice.entity;

import lombok.Data;

/**
 * 聊天请求 DTO
 */
@Data
public class ChatRequest {
    
    private Long userId;      // 用户 ID (从前端传入)
    private Long sessionId;   // 会话 ID
    private String msg;       // 用户消息
}
