package com.echozoo.aiservice.controller;

import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * 认证控制器 - 处理用户登录相关请求
 */
@RestController
@RequestMapping("/auth")
public class AuthController {

    @PostMapping("/login")
    public String login(@RequestParam String username, @RequestParam String password) {
        // 简化：直接返回 token(后面可换 JWT)
        return UUID.randomUUID().toString();
    }
}
