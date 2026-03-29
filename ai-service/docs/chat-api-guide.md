# 聊天接口使用指南

## 概述
聊天接口支持两种模式：
1. **简单模式** - 适合快速测试，不需要会话管理
2. **会话模式** - 完整的会话管理，自动保存对话历史

## API 接口

### 1. 简单聊天接口 (GET)

**接口**: `GET /chat/simple?msg={message}`

**说明**: 
- 直接调用 AI 生成回复
- 不保存对话记录
- 适合快速测试

**请求示例**:
```bash
curl -X GET "http://localhost:8080/chat/simple?msg=你好"
```

**响应示例**:
```
您好！有什么可以帮助您的吗？
```

---

### 2. 带会话管理的聊天接口 (POST) ⭐推荐

**接口**: `POST /chat`

**请求体** (JSON):
```json
{
  "userId": 1,
  "sessionId": 1,
  "msg": "我的订单怎么还没到？"
}
```

**参数说明**:
- `userId` (必填): 用户 ID，从前端传入
- `sessionId` (必填): 会话 ID，用于关联对话历史
- `msg` (必填): 用户消息内容

**响应示例**:
```json
{
  "code": 200,
  "message": "success",
  "data": "您好，请提供一下订单号，我帮您查询物流状态。"
}
```

**curl 示例**:
```bash
curl -X POST "http://localhost:8080/chat" \
  -H "Content-Type: application/json" \
  -d '{"userId": 1, "sessionId": 1, "msg": "我的订单怎么还没到？"}'
```

---

## 完整使用流程

### 步骤 1: 创建会话
```bash
curl -X POST "http://localhost:8080/session/create" \
  -H "Content-Type: application/json" \
  -d '{"userId": 1, "title": "订单咨询"}'
```

**响应**:
```json
{
  "code": 200,
  "message": "创建成功",
  "data": {
    "id": 1,
    "userId": 1,
    "title": "订单咨询",
    "createdAt": "2026-03-29T10:00:00",
    "updatedAt": "2026-03-29T10:00:00"
  }
}
```

### 步骤 2: 发送消息
```bash
curl -X POST "http://localhost:8080/chat" \
  -H "Content-Type: application/json" \
  -d '{"sessionId": 1, "msg": "我想查询订单状态"}'
```

**响应**:
```
您好，请提供一下订单号，我帮您查询。
```

### 步骤 3: 继续对话
```bash
curl -X POST "http://localhost:8080/chat" \
  -H "Content-Type: application/json" \
  -d '{"sessionId": 1, "msg": "订单号是 SF123456789"}'
```

### 步骤 4: 查看历史消息
```bash
curl -X GET "http://localhost:8080/session/history?sessionId=1"
```

**响应**:
```json
{
  "code": 200,
  "message": "success",
  "data": [
    {
      "id": 1,
      "sessionId": 1,
      "userId": null,
      "role": "user",
      "content": "我想查询订单状态",
      "createdAt": "2026-03-29T10:01:00"
    },
    {
      "id": 2,
      "sessionId": 1,
      "userId": null,
      "role": "ai",
      "content": "您好，请提供一下订单号，我帮您查询。",
      "createdAt": "2026-03-29T10:01:05"
    },
    {
      "id": 3,
      "sessionId": 1,
      "userId": null,
      "role": "user",
      "content": "订单号是 SF123456789",
      "createdAt": "2026-03-29T10:02:00"
    },
    {
      "id": 4,
      "sessionId": 1,
      "userId": null,
      "role": "ai",
      "content": "正在为您查询订单 SF123456789，请稍等...",
      "createdAt": "2026-03-29T10:02:05"
    }
  ]
}
```

---

## 核心功能

### 1. 自动保存对话
每次调用 `POST /chat` 接口时，系统会自动:
1. 保存用户消息到数据库
2. 调用 AI 生成回复
3. 保存 AI 回复到数据库

所有消息都会关联到指定的 `sessionId`。

### 2. RAG 知识库增强
系统会先从知识库检索相关信息，然后构造增强的 Prompt 发送给 AI。

### 3. 工具调用能力
AI 可以调用预定义的工具 (如 `OrderTool`) 来查询订单、物流等信息。

### 4. 上下文理解
通过会话管理，AI 可以理解多轮对话的上下文，提供更准确的回复。

---

## 代码结构

### Controller 层
[`ChatController.java`](file:///Users/dujf/code/monkey/ai-service/src/main/java/com/echozoo/aiservice/controller/ChatController.java)
- `/chat/simple` (GET) - 简单聊天
- `/chat` (POST) - 带会话管理的聊天

### Service 层
[`AiChatService.java`](file:///Users/dujf/code/monkey/ai-service/src/main/java/com/echozoo/aiservice/service/AiChatService.java)
- `chat(sessionId, question)` - 核心聊天逻辑

### Entity 层
[`ChatRequest.java`](file:///Users/dujf/code/monkey/ai-service/src/main/java/com/echozoo/aiservice/entity/ChatRequest.java) - 请求 DTO

---

## 前端集成示例

### JavaScript/TypeScript
```typescript
async function sendMessage(userId: number, sessionId: number, message: string) {
  const response = await fetch('http://localhost:8080/chat', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    body: JSON.stringify({
      userId: userId,
      sessionId: sessionId,
      msg: message
    })
  });
  
  const reply = await response.text();
  return reply;
}

// 使用示例
const reply = await sendMessage(1, 1, '你好');
console.log('AI 回复:', reply);
```

### Vue.js 示例
```vue
<script setup>
import { ref } from 'vue'

const userId = ref(1)
const sessionId = ref(1)
const message = ref('')
const loading = ref(false)

async function sendMessage() {
  if (!message.value.trim()) return
  
  loading.value = true
  try {
    const response = await fetch('http://localhost:8080/chat', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        userId: userId.value,
        sessionId: sessionId.value,
        msg: message.value
      })
    })
    
    const reply = await response.text()
    console.log('AI 回复:', reply)
    message.value = ''
  } finally {
    loading.value = false
  }
}
</script>
```

---

## 注意事项

1. **会话 ID 必须存在**: 确保在调用聊天接口前已经创建了会话
2. **跨域配置**: 已配置 CORS，允许前端跨域访问
3. **数据库连接**: 确保 MySQL 服务正常运行
4. **AI API Key**: 确保 DeepSeek API Key 有效

## 常见问题

### Q: 如何开始新的对话？
A: 先调用 `POST /session/create` 创建新会话，获取 sessionId 后再调用聊天接口。

### Q: 聊天记录保存在哪里？
A: 所有聊天记录都保存在 `chat_messages` 表中，通过 `session_id` 关联。

### Q: 可以删除聊天记录吗？
A: 可以调用 `DELETE /session/{sessionId}` 接口删除整个会话及其所有消息。

### Q: 支持哪些 AI 模型？
A: 当前配置使用 DeepSeek 模型，可以在 `application.yml` 中修改配置。
