# 知识库管理 API 文档

## 概述

知识库系统用于存储和管理电商客服相关的知识文档，支持添加、查询、删除等操作。AI 可以从知识库中检索相关信息来回答用户问题。

---

## 数据表结构

### knowledge_base 表

| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGINT | 主键，自增 |
| title | VARCHAR(200) | 文档标题，必填 |
| content | TEXT | 文档内容，必填 |
| embedding_json | LONGTEXT | 文本向量 (JSON 格式) |
| created_at | TIMESTAMP | 创建时间 |
| updated_at | TIMESTAMP | 更新时间 |

**索引**:
- `idx_title`: 标题索引
- `idx_content`: 全文索引 (MySQL)

---

## API 接口

### 1. 添加文档到知识库

**接口**: `POST /knowledge/add`

**请求体** (JSON):
```json
{
  "title": "退货流程",
  "content": "1. 在订单页面申请退货 2. 寄回商品 3. 等待仓库验收后退款"
}
```

**响应示例**:
```json
{
  "code": 200,
  "message": "添加成功"
}
```

**curl 示例**:
```bash
curl -X POST "http://localhost:8080/knowledge/add" \
  -H "Content-Type: application/json" \
  -d '{"title": "退货流程", "content": "1. 在订单页面申请退货 2. 寄回商品 3. 等待仓库验收后退款"}'
```

---

### 2. 批量添加文档

**接口**: `POST /knowledge/batch-add`

**请求体** (JSON Array):
```json
[
  {
    "title": "发货时间",
    "content": "工作日 24 小时内发货，节假日顺延"
  },
  {
    "title": "运费政策",
    "content": "订单满 99 元包邮，不满收取 10 元运费"
  }
]
```

**响应示例**:
```json
{
  "code": 200,
  "message": "批量添加成功"
}
```

**curl 示例**:
```bash
curl -X POST "http://localhost:8080/knowledge/batch-add" \
  -H "Content-Type: application/json" \
  -d '[{"title": "发货时间", "content": "工作日 24 小时内发货"}, {"title": "运费政策", "content": "满 99 包邮"}]'
```

---

### 3. 删除文档

**接口**: `DELETE /knowledge/{id}`

**路径参数**:
- id: 文档 ID

**响应示例**:
```json
{
  "code": 200,
  "message": "删除成功"
}
```

**curl 示例**:
```bash
curl -X DELETE "http://localhost:8080/knowledge/1"
```

---

### 4. 获取所有文档

**接口**: `GET /knowledge/list`

**响应示例**:
```json
{
  "code": 200,
  "message": "success",
  "data": [
    {
      "id": 1,
      "title": "退货流程",
      "content": "1. 在订单页面申请退货 2. 寄回商品 3. 等待仓库验收后退款",
      "embeddingJson": "[0.1,0.2,0.3...]",
      "createdAt": "2026-03-29T10:00:00",
      "updatedAt": "2026-03-29T10:00:00"
    },
    {
      "id": 2,
      "title": "发货时间",
      "content": "工作日 24 小时内发货",
      "embeddingJson": "[0.4,0.5,0.6...]",
      "createdAt": "2026-03-29T10:05:00",
      "updatedAt": "2026-03-29T10:05:00"
    }
  ]
}
```

**curl 示例**:
```bash
curl -X GET "http://localhost:8080/knowledge/list"
```

---

### 5. 根据 ID 获取文档

**接口**: `GET /knowledge/{id}`

**响应示例**:
```json
{
  "code": 200,
  "message": "success",
  "data": {
    "id": 1,
    "title": "退货流程",
    "content": "1. 在订单页面申请退货...",
    "embeddingJson": "[0.1,0.2,0.3...]"
  }
}
```

**curl 示例**:
```bash
curl -X GET "http://localhost:8080/knowledge/1"
```

---

### 6. 搜索知识库

**接口**: `GET /knowledge/search?keyword=xxx&limit=10`

**查询参数**:
- keyword (必填): 搜索关键词
- limit (可选): 返回数量限制，默认 10

**响应示例**:
```json
{
  "code": 200,
  "message": "success",
  "data": [
    {
      "id": 1,
      "title": "退货流程",
      "content": "1. 在订单页面申请退货 2. 寄回商品 3. 等待仓库验收后退款"
    },
    {
      "id": 3,
      "title": "售后服务",
      "content": "7 天无理由退换货..."
    }
  ]
}
```

**curl 示例**:
```bash
curl -X GET "http://localhost:8080/knowledge/search?keyword=退货&limit=5"
```

---

## 使用场景

### 场景 1: 初始化知识库

```bash
# 批量导入基础知识
curl -X POST "http://localhost:8080/knowledge/batch-add" \
  -H "Content-Type: application/json" \
  -d '[
    {"title": "退货流程", "content": "1. 申请退货 2. 寄回 3. 退款"},
    {"title": "发货时间", "content": "工作日 24 小时内发货"},
    {"title": "运费政策", "content": "满 99 元包邮"},
    {"title": "售后服务", "content": "7 天无理由退换"},
    {"title": "发票说明", "content": "支持电子发票和纸质发票"}
  ]'
```

### 场景 2: 更新知识库

```bash
# 先删除旧文档
curl -X DELETE "http://localhost:8080/knowledge/1"

# 再添加新文档
curl -X POST "http://localhost:8080/knowledge/add" \
  -H "Content-Type: application/json" \
  -d '{"title": "退货流程", "content": "新版：1. 在线申请 2. 上门取件 3. 极速退款"}'
```

### 场景 3: 查询特定知识

```bash
# 搜索所有关于"退货"的知识
curl -X GET "http://localhost:8080/knowledge/search?keyword=退货"
```

---

## 与 AI 聊天的集成

### RagService 自动检索

当用户提问时，[`RagService`](file:///Users/dujf/code/monkey/ai-service/src/main/java/com/echozoo/aiservice/service/RagService.java) 会自动从知识库检索相关信息:

```java
// AiChatService.chat() 方法中
String context = ragService.search(question);
// context 示例："知识库：退货流程：1. 申请退货 2. 寄回 3. 退款"
```

### 完整的聊天流程

```
用户: 怎么退货？
  ↓
AiChatService.chat(sessionId, userId, "怎么退货？")
  ├─ 步骤 1: RagService.search("怎么退货？")
  │   └─ 从 knowledge_base 检索相关知识
  ├─ 步骤 2: 构造 Prompt(包含知识库内容)
  ├─ 步骤 3: 调用 AI 生成回复
  └─ 步骤 4: 返回答案
```

**AI 收到的 Prompt**:
```
你是优秀的高级 ai 开发工程师：

规则:
- 不要编造
- 简洁回答
- 优先使用知识库

知识库:
退货流程：1. 申请退货 2. 寄回商品 3. 等待退款

历史对话:
(空)

当前问题:
怎么退货？
```

**AI 回复**:
```
您好，退货流程如下：
1. 在订单页面申请退货
2. 将商品寄回
3. 等待仓库验收后退款
```

---

## 技术实现

### 核心组件

#### 1. Entity: [`Knowledge`](file:///Users/dujf/code/monkey/ai-service/src/main/java/com/echozoo/aiservice/entity/Knowledge.java)
- 映射 `knowledge_base` 表
- 支持向量数据存储 (JSON 格式)

#### 2. Repository: [`KnowledgeRepository`](file:///Users/dujf/code/monkey/ai-service/src/main/java/com/echozoo/aiservice/repository/KnowledgeRepository.java)
- 继承 JpaRepository
- 提供标题和内容模糊查询

#### 3. Service: [`KnowledgeService`](file:///Users/dujf/code/monkey/ai-service/src/main/java/com/echozoo/aiservice/service/KnowledgeService.java)
- `addDocument()` - 添加文档并生成向量
- `searchByKeyword()` - 基于关键词搜索
- `getAllDocuments()` - 获取所有文档

#### 4. Controller: [`KnowledgeController`](file:///Users/dujf/code/monkey/ai-service/src/main/java/com/echozoo/aiservice/controller/KnowledgeController.java)
- RESTful API 接口
- 统一的响应格式

---

## 向量嵌入 (Embedding)

### 工作原理

```
文档内容 → EmbeddingModel → 向量 → JSON → 数据库
                              ↓
用户问题 → EmbeddingModel → 向量 → 相似度计算 → 最匹配的文档
```

### 配置说明

在 [`application.yml`](file:///Users/dujf/code/monkey/ai-service/src/main/resources/application.yml) 中已配置:

```yaml
spring:
  ai:
    openai:
      api-key: sk-xxx
      base-url: https://api.deepseek.com
      chat:
        options:
          model: deepseek-chat
```

系统会自动使用 DeepSeek 的 Embedding 模型生成向量。

---

## 性能优化建议

### 1. 索引优化
```sql
-- 已创建的索引
CREATE INDEX idx_title ON knowledge_base(title);
CREATE FULLTEXT INDEX idx_content ON knowledge_base(content);
```

### 2. 分页查询
当数据量大时，建议为 `/knowledge/list` 接口添加分页:

```java
@GetMapping("/list")
public Page<Knowledge> list(@RequestParam int page, @RequestParam int size) {
    return knowledgeRepository.findAll(PageRequest.of(page, size));
}
```

### 3. 缓存策略
可以缓存热门搜索结果:

```java
@Cacheable(value = "knowledge", key = "#keyword")
public List<Knowledge> searchByKeyword(String keyword, int limit) {
    // ...
}
```

---

## 测试用例

### Test 1: 添加单个文档
```bash
POST /knowledge/add
{"title": "测试文档", "content": "这是测试内容"}
```

### Test 2: 批量添加
```bash
POST /knowledge/batch-add
[
  {"title": "文档 1", "content": "内容 1"},
  {"title": "文档 2", "content": "内容 2"}
]
```

### Test 3: 搜索
```bash
GET /knowledge/search?keyword=测试&limit=10
```

### Test 4: 删除
```bash
DELETE /knowledge/1
```

---

## 注意事项

1. **向量存储**: 当前使用 JSON 格式存储在 LONGTEXT 字段，适合开发和测试
2. **生产环境**: 建议使用专业的向量数据库 (如 Milvus, Pinecone, Weaviate)
3. **内容长度**: 单条文档内容建议不超过 2000 字，便于向量和检索
4. **定期清理**: 及时删除过期或无效的知识文档

---

## 后续优化方向

1. **向量数据库集成**: 使用专业的向量存储方案
2. **语义检索**: 基于向量相似度而非关键词匹配
3. **混合检索**: 结合关键词和向量两种方式
4. **知识图谱**: 建立知识点之间的关联关系
5. **版本管理**: 支持文档版本控制和历史记录
6. **权限控制**: 区分不同角色的读写权限
