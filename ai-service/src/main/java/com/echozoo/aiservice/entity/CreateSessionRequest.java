package com.echozoo.aiservice.entity;

import lombok.Data;

/**
 * 会话创建请求 DTO
 */
@Data
public class CreateSessionRequest {
    
    private Long userId;
    private String title;
}
