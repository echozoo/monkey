# 历史对话上下文加载实现

## 功能说明

AI 现在可以理解多轮对话的上下文，能够根据之前的对话历史提供更准确的回复。

## 实现逻辑

### 1. 核心流程

```
用户发起聊天请求
    ↓
AiChatService.chat(userId, sessionId, question)
    ├─ 步骤 1: 检索知识库 (RAG)
    ├─ 步骤 2: 加载历史对话上下文 ⭐新增
    │   └─ 从数据库获取最近 10 条消息
    ├─ 步骤 3: 构造 Prompt(带历史对话)
    ├─ 步骤 4: 调用 AI 生成回复
    ├─ 步骤 5: 保存消息记录
    └─ 步骤 6: 更新会话标题 (如果是首次对话)
```

---

### 2. 关键代码

#### [`AiChatService.loadHistoryContext()`](file:///Users/dujf/code/monkey/ai-service/src/main/java/com/echozoo/aiservice/service/AiChatService.java#L70-L85)
```java
private List<String> loadHistoryContext(Long sessionId) {
    // 获取最近 10 条历史消息作为上下文
    List<ChatMessage> messages = sessionService.getHistory(sessionId);
    
    // 限制历史消息数量，避免超出 token 限制
    int maxHistory = 10;
    if (messages.size() > maxHistory) {
        messages = messages.subList(messages.size() - maxHistory, messages.size());
    }
    
    // 转换为字符串格式
    return messages.stream()
            .map(msg -> msg.getRole() + ": " + msg.getContent())
            .toList();
}
```

**设计要点**:
- ✅ 限制最多 10 条历史消息，防止 token 超限
- ✅ 使用最近的对话，保证上下文相关性
- ✅ 格式化为 `"role: content"` 格式，便于 AI 理解

---

#### [`CustomerPrompt.buildWithHistory()`](file:///Users/dujf/code/monkey/ai-service/src/main/java/com/echozoo/aiservice/ai/prompt/CustomerPrompt.java#L30-L62)
```java
public String buildWithHistory(String context, List<String> history, String question) {
    StringBuilder sb = new StringBuilder();
    sb.append("""
你是优秀的高级 ai 开发工程师：

规则：
- 不要编造
- 简洁回答
- 优先使用知识库
- 结合历史对话理解上下文

知识库：
%s

历史对话：
""".formatted(context));

// 添加历史对话
for (String msg : history) {
    sb.append(msg).append("\n");
}

sb.append("\n当前问题:\n").append(question);

return sb.toString();
}
```

---

### 3. Prompt 结构示例

**完整 Prompt 示例**:
```
你是优秀的高级 ai 开发工程师：

规则：
- 不要编造
- 简洁回答
- 优先使用知识库
- 结合历史对话理解上下文

知识库：
退货流程：1. 申请退货 2. 寄回商品 3. 等待退款

历史对话：
user: 我想退货
assistant: 您好，请提供订单号，我帮您处理退货
user: 订单号是 SF123456
assistant: 已收到您的订单 SF123456，请问退货原因是？

当前问题:
商品有质量问题
```

---

## 使用场景对比

### 场景 1: 无历史对话 (第一次咨询)

**用户输入**: "怎么退货？"

**AI 回复**:
```
您好，退货流程如下：
1. 在订单页面申请退货
2. 寄回商品
3. 等待仓库验收后退款
```

---

### 场景 2: 有历史对话 (多轮交流) ⭐

**历史对话**:
```
user: 我想退货
assistant: 您好，请提供订单号，我帮您处理退货
user: 订单号是 SF123456
assistant: 已收到您的订单 SF123456，请问退货原因是？
```

**当前问题**: "商品有质量问题"

**AI 回复** (能理解上下文):
```
好的，已记录您的退货原因：商品质量问题。
我们会安排快递上门取件，请注意保持商品完好。
```

**优势**: AI 知道这是在继续讨论退货的事情，不需要重复提供订单号。

---

### 场景 3: 长对话历史

**对话记录**: 20 条消息

**处理方式**:
- ✅ 自动截取最近 10 条
- ✅ 保留最相关的上下文
- ✅ 避免 token 超限

---

## 技术细节

### 1. 性能优化

| 优化点 | 说明 | 效果 |
|--------|------|------|
| **限制数量** | 最多加载 10 条历史 | 减少 token 消耗 |
| **流式处理** | 使用 Stream API 转换格式 | 代码简洁高效 |
| **按需加载** | 只在需要时查询数据库 | 减少不必要的 IO |

### 2. Token 管理

假设每条消息平均 50 tokens:
- 10 条历史 = 500 tokens
- 知识库 = 200 tokens
- 当前问题 = 50 tokens
- **总计约 750 tokens**,远低于模型限制

### 3. 数据格式

**历史对话格式**:
```
user: 你好
assistant: 您好！有什么可以帮助您？
user: 我想查询订单
assistant: 请提供订单号
```

这种格式让 AI 能够清晰地区分不同角色的发言。

---

## 配置参数

### 可调整的参数

```java
// 在 AiChatService.loadHistoryContext() 中
int maxHistory = 10;  // 可调整为 5, 15, 20 等
```

**建议值**:
- **短对话**: 5-8 条 (快速响应)
- **标准对话**: 10-15 条 (平衡性能和上下文)
- **复杂对话**: 20 条 (需要更多上下文)

---

## 边界情况处理

### 1. 无历史对话
```java
if (messages.isEmpty()) {
    // history 为空列表
    // Prompt 中历史对话部分为空，不影响 AI 理解
}
```

### 2. 历史对话过长
```java
if (messages.size() > maxHistory) {
    messages = messages.subList(messages.size() - maxHistory, messages.size());
    // 只保留最近的对话
}
```

### 3. 特殊字符处理
历史消息中的特殊字符、换行符等都会被正确传递给 AI。

---

## 测试用例

### Test 1: 两轮对话

```bash
# 第一轮
POST /chat
{"userId": 1, "sessionId": 1, "msg": "你好"}
# AI: 您好！有什么可以帮助您？

# 第二轮
POST /chat
{"userId": 1, "sessionId": 1, "msg": "我想退货"}
# AI 能看到"你好"的对话历史
```

### Test 2: 多轮对话

```bash
# 第 1 轮
POST /chat {"sessionId": 2, "msg": "订单怎么还没到？"}
# AI: 请提供订单号

# 第 2 轮  
POST /chat {"sessionId": 2, "msg": "SF123456"}
# AI: 已查询到您的订单...

# 第 3 轮
POST /chat {"sessionId": 2, "msg": "什么时候能到？"}
# AI 能理解这是在问 SF123456 订单的物流信息
```

### Test 3: 超长对话

```bash
# 发送 25 条消息后
POST /chat {"sessionId": 3, "msg": "总结下我们聊了什么"}
# AI 只能看到最近 10 条消息
```

---

## 优势分析

### 用户体验提升 🎯
- ✅ **无需重复信息**: 用户不需要反复说明背景
- ✅ **自然对话**: 更像与人交流，而非机械问答
- ✅ **上下文连贯**: AI 能记住之前的讨论内容

### 技术优势 🛠️
- ✅ **简单高效**: 代码改动最小化
- ✅ **易于扩展**: 可以轻松调整历史消息数量
- ✅ **性能可控**: token 使用量在预期范围内

### 业务价值 💰
- ✅ **提高满意度**: 更智能的交互体验
- ✅ **增加粘性**: 用户更愿意持续使用
- ✅ **降低门槛**: 新用户也能快速上手

---

## 与 RAG 的结合

系统同时支持两种上下文:

```
┌─────────────────────────────────────┐
│         最终 Prompt                 │
├─────────────────────────────────────┤
│ 1. 系统指令                         │
│    - 角色定位                        │
│    - 回答规则                       │
├─────────────────────────────────────┤
│ 2. 知识库上下文 (RAG) ⭐           │
│    - 相关业务规则                   │
│    - 产品知识                       │
├─────────────────────────────────────┤
│ 3. 历史对话 (Session) ⭐           │
│    - 最近的交流内容                 │
│    - 用户偏好和背景                 │
├─────────────────────────────────────┤
│ 4. 当前问题                         │
└─────────────────────────────────────┘
```

**RAG vs Session**:
- **RAG**: 静态知识，来自文档/数据库
- **Session**: 动态上下文，来自当前对话

---

## 后续优化方向

1. **智能截断**: 基于重要性筛选历史消息，而非简单的 FIFO
2. **摘要压缩**: 使用 AI 将长对话压缩成摘要
3. **权重机制**: 给不同的历史消息设置不同权重
4. **多会话支持**: 跨会话引用相关历史信息

---

## 监控指标

建议监控以下指标:

- **平均历史消息数**: 了解实际使用情况
- **Token 使用量**: 控制成本
- **响应时间**: 确保性能不受影响
- **用户满意度**: 评估效果
