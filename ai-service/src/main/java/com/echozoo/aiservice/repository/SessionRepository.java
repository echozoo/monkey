package com.echozoo.aiservice.repository;

import com.echozoo.aiservice.entity.Session;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

/**
 * 会话数据访问接口
 */
public interface SessionRepository extends JpaRepository<Session, Long> {
    
    /**
     * 根据用户 ID 查询所有会话
     */
    List<Session> findByUserIdOrderByUpdatedAtDesc(Long userId);
    
    /**
     * 根据用户 ID 和会话 ID 查询会话
     */
    Session findByIdAndUserId(Long id, Long userId);
}
