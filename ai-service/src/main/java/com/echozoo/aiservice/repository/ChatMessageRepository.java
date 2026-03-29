package com.echozoo.aiservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.echozoo.aiservice.entity.ChatMessage;
import java.util.List;

/**
 * 聊天消息数据访问接口
 */
public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {
    
    List<ChatMessage> findByUserIdOrderByCreatedAtAsc(Long userId);
    
    List<ChatMessage> findBySessionIdOrderByCreatedAtAsc(Long sessionId);
    
    void deleteBySessionId(Long sessionId);
}
