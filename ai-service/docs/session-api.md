# 会话管理 API 文档

## 概述
会话管理功能用于管理用户的对话历史，支持创建会话、查询会话列表和获取会话历史消息。

## 数据表结构

### sessions 表
| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGINT | 主键，自增 |
| user_id | BIGINT | 用户 ID，必填 |
| title | VARCHAR(200) | 会话标题，可选 |
| created_at | TIMESTAMP | 创建时间 |
| updated_at | TIMESTAMP | 更新时间 |

### chat_messages 表 (已有)
| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGINT | 主键，自增 |
| session_id | BIGINT | 会话 ID，必填 |
| user_id | BIGINT | 用户 ID，必填 |
| role | VARCHAR | 角色 (user/assistant/system) |
| content | TEXT | 消息内容 |
| created_at | TIMESTAMP | 创建时间 |

## API 接口

### 1. 获取用户会话列表
**接口**: `GET /session/list`

**参数**:
- userId (query, 必填): 用户 ID

**响应示例**:
```json
{
  "code": 200,
  "message": "success",
  "data": [
    {
      "id": 1,
      "userId": 1,
      "title": "订单问题",
      "createdAt": "2026-03-29T10:00:00",
      "updatedAt": "2026-03-29T10:30:00"
    },
    {
      "id": 2,
      "userId": 1,
      "title": "物流咨询",
      "createdAt": "2026-03-28T09:00:00",
      "updatedAt": "2026-03-28T09:20:00"
    }
  ]
}
```

**curl 示例**:
```bash
curl -X GET "http://localhost:8080/session/list?userId=1"
```

---

### 2. 获取会话历史消息
**接口**: `GET /session/history`

**参数**:
- sessionId (query, 必填): 会话 ID

**响应示例**:
```json
{
  "code": 200,
  "message": "success",
  "data": [
    {
      "id": 1,
      "sessionId": 1,
      "userId": 1,
      "role": "user",
      "content": "我的订单怎么还没到？",
      "createdAt": "2026-03-29T10:00:00"
    },
    {
      "id": 2,
      "sessionId": 1,
      "userId": 1,
      "role": "assistant",
      "content": "您好，请提供一下订单号，我帮您查询",
      "createdAt": "2026-03-29T10:00:05"
    }
  ]
}
```

**curl 示例**:
```bash
curl -X GET "http://localhost:8080/session/history?sessionId=1"
```

---

### 3. 创建新会话
**接口**: `POST /session/create`

**请求体** (JSON):
```json
{
  "userId": 1,
  "title": "新会话"
}
```

**参数说明**:
- userId (必填): 用户 ID
- title (可选): 会话标题

**响应示例**:
```json
{
  "code": 200,
  "message": "创建成功",
  "data": {
    "id": 3,
    "userId": 1,
    "title": "新会话",
    "createdAt": "2026-03-29T11:00:00",
    "updatedAt": "2026-03-29T11:00:00"
  }
}
```

**curl 示例**:
```bash
curl -X POST "http://localhost:8080/session/create" \
  -H "Content-Type: application/json" \
  -d '{"userId": 1, "title": "新会话"}'
```

---

## 使用场景

### 完整的聊天流程
1. **创建会话**: 用户开始新的对话时调用
   ```bash
   POST /session/create
   {"userId": 1, "title": "订单咨询"}
   ```

2. **发送消息**: 在聊天过程中，将消息关联到会话
   ```java
   // 在 AiChatService 中
   sessionService.save(sessionId, userId, "user", question);
   sessionService.save(sessionId, userId, "ai", answer);
   ```

3. **查看历史**: 用户可以随时查看之前的对话历史
   ```bash
   GET /session/history?sessionId=1
   ```

4. **查看会话列表**: 查看所有历史会话
   ```bash
   GET /session/list?userId=1
   ```

## 注意事项

1. **事务管理**: `createSession()` 和 `deleteSession()` 方法使用了 `@Transactional` 注解，确保数据一致性
2. **权限控制**: 当前实现未做权限验证，生产环境建议添加用户认证和授权
3. **软删除**: 如需保留数据，可实现软删除而非物理删除
4. **分页查询**: 当消息量大时，建议为 `/session/history` 接口添加分页功能

## 后续优化建议

1. 添加会话标题自动生成 (基于首次对话内容)
2. 实现会话的软删除和回收站功能
3. 添加会话最后一条消息的预览字段
4. 支持会话的置顶和归档功能
5. 添加消息的分页查询
