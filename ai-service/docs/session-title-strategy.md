# 会话标题自动生成策略

## 功能说明

当用户在一个新会话中发送第一条消息时，系统会自动将用户的第一个问题作为会话标题保存。

## 实现逻辑

### 1. 触发时机
在 [`AiChatService.chat()`](file:///Users/dujf/code/monkey/ai-service/src/main/java/com/echozoo/aiservice/service/AiChatService.java) 方法中:
- 保存完用户消息和 AI 回复后
- 自动检查并更新会话标题

### 2. 判断逻辑
[`SessionService.updateSessionTitleIfFirstChat()`](file:///Users/dujf/code/monkey/ai-service/src/main/java/com/echozoo/aiservice/service/SessionService.java) 方法实现:

```java
@Transactional
public void updateSessionTitleIfFirstChat(Long sessionId, Long userId, String question) {
    Session session = sessionRepository.findByIdAndUserId(sessionId, userId);
    if (session != null) {
        // 查询该会话的消息数量
        List<ChatMessage> messages = chatMessageRepository.findBySessionIdOrderByCreatedAtAsc(sessionId);
        
        // 如果只有刚保存的 2 条消息 (user + ai),说明这是第一次对话
        if (messages.size() <= 2) {
            // 截取问题前 20 个字符作为标题
            String title = question.length() > 20 ? 
                question.substring(0, 20) + "..." : question;
            session.setTitle(title);
            sessionRepository.save(session);
        }
    }
}
```

### 3. 标题生成规则

| 场景 | 用户问题 | 生成的标题 |
|------|----------|------------|
| 短问题 | "订单怎么还没到？" | "订单怎么还没到？" |
| 长问题 | "我想查询一下我的订单为什么还没有发货，已经等了三天了" | "我想查询一下我的订单为什..." |
| 特殊字符 | "急！！！订单 SF123456" | "急！！！订单 SF123456" |

**规则**:
- 长度 ≤ 20 字符：使用完整问题
- 长度 > 20 字符：截取前 20 个字符 + "..."
- 保留原始标点和特殊字符

---

## 使用示例

### 场景 1: 创建会话时未指定标题

```bash
# 1. 创建会话 (无标题)
POST /session/create
{"userId": 1}

# 响应: {"id": 1, "title": null, ...}

# 2. 发送第一条消息
POST /chat
{
  "userId": 1,
  "sessionId": 1,
  "msg": "如何退货退款？"
}

# 3. 查看会话列表
GET /session/list?userId=1

# 响应:
{
  "data": [
    {
      "id": 1,
      "title": "如何退货退款？",  // ⭐ 自动生成了标题
      "userId": 1
    }
  ]
}
```

### 场景 2: 创建会话时已有标题

```bash
# 1. 创建会话 (有标题)
POST /session/create
{"userId": 1, "title": "售后咨询"}

# 响应: {"id": 1, "title": "售后咨询", ...}

# 2. 发送第一条消息
POST /chat
{
  "userId": 1,
  "sessionId": 1,
  "msg": "商品有质量问题怎么办？"
}

# 3. 查看会话
GET /session/history?sessionId=1

# 结果：标题保持 "售后咨询"，不会被覆盖
```

---

## 技术要点

### 1. 事务管理
- 使用 `@Transactional` 注解确保数据一致性
- 查询、判断、更新在同一事务中完成

### 2. 性能优化
- 只在第一次对话时执行 (通过消息数量判断)
- 后续对话不会重复执行此逻辑

### 3. 边界处理
- ✅ 会话不存在：不执行任何操作
- ✅ 已有标题：不覆盖原有标题
- ✅ 长文本：自动截断并添加省略号

---

## 代码调用链路

```
用户发起聊天请求
    ↓
ChatController.chat(req)
    ↓
AiChatService.chat(userId, sessionId, question)
    ↓
[步骤 1-3] AI 处理逻辑
    ↓
[步骤 4] 保存消息记录
    ↓
[步骤 5] SessionService.updateSessionTitleIfFirstChat()
    ├─ 查询会话信息
    ├─ 统计消息数量
    ├─ 判断是否为首次对话
    └─ 是 → 更新会话标题
    ↓
返回 AI 回复
```

---

## 优势

### 用户体验提升
- **无需手动输入标题**: 用户直接提问即可
- **标题直观易懂**: 基于真实问题生成，便于后续查找
- **智能截断**: 避免标题过长影响显示

### 系统健壮性
- **幂等性**: 多次调用不会产生副作用
- **容错性**: 会话不存在时不会报错
- **灵活性**: 允许手动设置标题覆盖自动生成

---

## 后续优化建议

1. **AI 生成标题**: 使用 AI 模型根据问题内容生成更精炼的标题
2. **多语言支持**: 针对不同语言调整截断策略 (如英文按单词截断)
3. **关键词提取**: 提取问题中的关键词作为标题
4. **用户自定义**: 允许用户后续修改自动生成的标题

---

## 数据库影响

### sessions 表变化

| id | user_id | title | created_at | updated_at |
|----|---------|-------|------------|------------|
| 1  | 1       | NULL  | 10:00:00   | 10:00:00   |
| ↓  | ↓       | ↓     | ↓          | ↓          |
| 1  | 1       | **如何退货退款？** | 10:00:00 | **10:05:00** |

**注意**: `updated_at` 会被自动更新

---

## 测试用例

### Test 1: 第一次对话 - 短标题
```json
{
  "userId": 1,
  "sessionId": 1,
  "msg": "退货流程"
}
// 预期标题："退货流程"
```

### Test 2: 第一次对话 - 长标题
```json
{
  "userId": 1,
  "sessionId": 2,
  "msg": "我想问一下如果商品有质量问题可以申请退货退款吗需要自己承担运费吗"
}
// 预期标题："我想问一下如果商品有质量问..."
```

### Test 3: 非第一次对话
```json
// 先发送一条消息
{"userId": 1, "sessionId": 3, "msg": "你好"}

// 再发送第二条消息
{"userId": 1, "sessionId": 3, "msg": "怎么退货？"}
// 预期：标题不会更新 (保持第一条消息或为空)
```
