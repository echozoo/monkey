package com.echozoo.aiservice.service;

import com.echozoo.aiservice.entity.ChatMessage;
import com.echozoo.aiservice.entity.Session;
import com.echozoo.aiservice.repository.ChatMessageRepository;
import com.echozoo.aiservice.repository.SessionRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 会话管理服务
 */
@Service
public class SessionService {

    @Autowired
    private ChatMessageRepository chatMessageRepository;
    
    @Autowired
    private SessionRepository sessionRepository;

    /**
     * 保存消息到指定会话
     */
    public void save(Long sessionId, Long userId, String role, String content) {
        ChatMessage msg = new ChatMessage();
        msg.setSessionId(sessionId);
        msg.setUserId(userId);
        msg.setRole(role);
        msg.setContent(content);
        chatMessageRepository.save(msg);
    }

    /**
     * 获取用户历史对话记录 (不区分会话）
     */
    public List<ChatMessage> history(Long userId) {
        return chatMessageRepository.findByUserIdOrderByCreatedAtAsc(userId);
    }
    
    /**
     * 获取指定会话的历史消息
     */
    public List<ChatMessage> getHistory(Long sessionId) {
        return chatMessageRepository.findBySessionIdOrderByCreatedAtAsc(sessionId);
    }
    
    /**
     * 创建新会话
     */
    @Transactional
    public Session createSession(Long userId, String title) {
        Session session = new Session();
        session.setUserId(userId);
        session.setTitle(title);
        return sessionRepository.save(session);
    }
    
    /**
     * 获取用户的所有会话列表
     */
    public List<Session> getUserSessions(Long userId) {
        return sessionRepository.findByUserIdOrderByUpdatedAtDesc(userId);
    }
    
    /**
     * 获取指定会话详情
     */
    public Session getSessionDetail(Long sessionId, Long userId) {
        return sessionRepository.findByIdAndUserId(sessionId, userId);
    }
    
    /**
     * 如果是第一次对话，更新会话标题为用户消息
     * @param sessionId 会话 ID
     * @param userId 用户 ID
     * @param question 用户问题
     */
    @Transactional
    public void updateSessionTitleIfFirstChat(Long sessionId, Long userId, String question) {
        Session session = sessionRepository.findByIdAndUserId(sessionId, userId);
        if (session != null) {
            // 查询该会话的消息数量
            List<ChatMessage> messages = chatMessageRepository.findBySessionIdOrderByCreatedAtAsc(sessionId);
            // 如果只有刚保存的 2 条消息 (user + ai),说明这是第一次对话
            if (messages.size() <= 2) {
                // 截取问题前 20 个字符作为标题
                String title = question.length() > 20 ? question.substring(0, 20) + "..." : question;
                session.setTitle(title);
                sessionRepository.save(session);
            }
        }
    }
    
    /**
     * 删除会话
     */
    @Transactional
    public void deleteSession(Long sessionId, Long userId) {
        // 先删除该会话下的所有消息
        chatMessageRepository.deleteBySessionId(sessionId);
        // 再删除会话本身
        sessionRepository.deleteById(sessionId);
    }
}
