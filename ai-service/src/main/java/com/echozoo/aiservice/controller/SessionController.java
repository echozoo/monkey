package com.echozoo.aiservice.controller;

import com.echozoo.aiservice.entity.ChatMessage;
import com.echozoo.aiservice.entity.CreateSessionRequest;
import com.echozoo.aiservice.entity.Session;
import com.echozoo.aiservice.service.SessionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 会话管理控制器
 */
@RestController
@RequestMapping("/session")
public class SessionController {

    @Autowired
    private SessionService sessionService;

    /**
     * 获取用户的所有会话列表
     * GET /session/list?userId={userId}
     */
    @GetMapping("/list")
    public Map<String, Object> getSessionList(@RequestParam Long userId) {
        Map<String, Object> response = new HashMap<>();
        try {
            List<Session> sessions = sessionService.getUserSessions(userId);
            response.put("code", 200);
            response.put("message", "success");
            response.put("data", sessions);
        } catch (Exception e) {
            response.put("code", 500);
            response.put("message", "获取会话列表失败：" + e.getMessage());
        }
        return response;
    }

    /**
     * 获取指定会话的历史消息记录
     * GET /session/history?sessionId={sessionId}
     */
    @GetMapping("/history")
    public Map<String, Object> getHistory(@RequestParam Long sessionId) {
        Map<String, Object> response = new HashMap<>();
        try {
            List<ChatMessage> messages = sessionService.getHistory(sessionId);
            response.put("code", 200);
            response.put("message", "success");
            response.put("data", messages);
        } catch (Exception e) {
            response.put("code", 500);
            response.put("message", "获取历史记录失败：" + e.getMessage());
        }
        return response;
    }

    /**
     * 创建一个新的会话
     * POST /session/create
     */
    @PostMapping("/create")
    public Map<String, Object> createSession(@RequestBody CreateSessionRequest request) {
        Map<String, Object> response = new HashMap<>();
        try {
            Session session = sessionService.createSession(request.getUserId(), request.getTitle());
            
            response.put("code", 200);
            response.put("message", "创建成功");
            response.put("data", session);
        } catch (Exception e) {
            response.put("code", 500);
            response.put("message", "创建会话失败：" + e.getMessage());
        }
        return response;
    }
}
