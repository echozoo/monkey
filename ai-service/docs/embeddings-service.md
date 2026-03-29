# OpenAI Embeddings Service 实现文档

## 概述

[`OpenAIEmbeddingsService`](file:///Users/dujf/code/monkey/ai-service/src/main/java/com/echozoo/aiservice/service/OpenAIEmbeddingsService.java) 用于生成文本向量 (Embedding),是 RAG(检索增强生成) 系统的核心组件。

---

## 实现方式

### 使用 Spring AI 的 EmbeddingModel

系统基于 **Spring AI** 框架实现，自动注入 `EmbeddingModel` Bean,该 Bean 已配置使用 DeepSeek API。

```java
@Service
public class OpenAIEmbeddingsService {

    @Autowired
    private EmbeddingModel embeddingModel;

    public List<Double> createEmbedding(String text) {
        // 调用 Spring AI 生成向量
        EmbeddingResponse response = embeddingModel.embedForResponse(List.of(text));
        
        // 转换为 Double 列表返回
        float[] floats = response.getResult().getOutput();
        List<Double> result = new ArrayList<>();
        for (float f : floats) {
            result.add((double) f);
        }
        return result;
    }
}
```

---

## 工作原理

### 1. 配置链

```
application.yml
    ↓
spring.ai.openai.* 配置
    ↓
Spring AI 自动配置 OpenAiEmbeddingModel
    ↓
注入到 OpenAIEmbeddingsService.embeddingModel
    ↓
调用 DeepSeek API 生成向量
```

### 2. 数据流

```
文本输入 → EmbeddingModel → float[] → List<Double> → JSON → 数据库
                                                    ↓
用户问题 → EmbeddingModel → List<Double> → 相似度计算 → 最匹配的文档
```

---

## API 接口

### 1. 生成单个向量

```java
/**
 * 生成文本向量
 * @param text 输入文本
 * @return 向量列表 (Double 类型)
 */
public List<Double> createEmbedding(String text)
```

**使用示例**:
```java
@Autowired
private OpenAIEmbeddingsService embeddingsService;

String content = "退货流程：1.申请 2.寄回 3.退款";
List<Double> vector = embeddingsService.createEmbedding(content);
// vector: [0.1, -0.2, 0.5, ...] (1536 维)
```

---

### 2. 批量生成向量

```java
/**
 * 批量生成向量
 * @param texts 文本列表
 * @return 向量列表的列表
 */
public List<List<Double>> createEmbeddings(List<String> texts)
```

**使用示例**:
```java
List<String> documents = List.of(
    "退货流程说明",
    "发货时间说明", 
    "运费政策"
);

List<List<Double>> vectors = embeddingsService.createEmbeddings(documents);
// vectors: [[0.1,-0.2,...], [0.3,0.1,...], [-0.1,0.4,...]]
```

---

## 在知识库中的应用

### KnowledgeService 集成

```java
@Service
public class KnowledgeService {

    @Autowired
    private OpenAIEmbeddingsService embeddingsService;
    
    @Autowired
    private ObjectMapper objectMapper;

    @Transactional
    public void addDocument(String title, String content) {
        // 1. 生成文本向量
        List<Double> embedding = embeddingsService.createEmbedding(content);
        
        // 2. 转换为 JSON 存储
        String embeddingJson = objectMapper.writeValueAsString(embedding);
        
        // 3. 保存到数据库
        Knowledge doc = new Knowledge();
        doc.setTitle(title);
        doc.setContent(content);
        doc.setEmbedding(embeddingJson);  // ⭐ 存储向量
        knowledgeRepository.save(doc);
    }
}
```

---

## 完整的 RAG 流程

### 添加知识 (离线)

```
文档内容 → OpenAIEmbeddingsService.createEmbedding()
              ↓
         生成向量 (1536 维)
              ↓
         转为 JSON 格式
              ↓
         保存到 knowledge_base 表
```

### 检索知识 (在线)

```
用户问题："怎么退货？"
    ↓
RagService.search()
    ├─ 从知识库检索相关文档
    │   (当前使用关键词匹配)
    └─ 返回相关知识上下文
    ↓
构造 Prompt:
"""
知识库:
退货流程：1.申请 2.寄回 3.退款

当前问题:
怎么退货？
"""
    ↓
AI 生成回复
```

---

## 向量特性

### DeepSeek text-embedding-3-small

| 特性 | 说明 |
|------|------|
| **维度** | 1536 维 |
| **类型** | Float (转为 Double 存储) |
| **最大输入** | 8191 tokens |
| **语言支持** | 中文、英文等多语言 |
| **用途** | 语义搜索、文本相似度 |

### 向量示例

```
文本："你好世界"
向量：[0.0123, -0.0456, 0.0789, ..., 0.0321] (1536 个数字)
```

---

## 数据存储

### knowledge_base 表结构

```sql
CREATE TABLE knowledge_base (
    id BIGINT PRIMARY KEY,
    title VARCHAR(200),
    content TEXT,
    embedding_json LONGTEXT,  -- ⭐ 存储向量的 JSON 字符串
    created_at TIMESTAMP,
    updated_at TIMESTAMP
);
```

### JSON 格式

```json
[
  0.0123456,
  -0.0234567,
  0.0345678,
  ...
  (共 1536 个数字)
]
```

---

## 性能优化建议

### 1. 批量处理
```java
// 推荐：批量生成向量
List<String> texts = getAllDocuments();
List<List<Double>> vectors = embeddingsService.createEmbeddings(texts);
```

### 2. 缓存机制
```java
@Cacheable(value = "embeddings", key = "#text")
public List<Double> createEmbedding(String text) {
    // ...
}
```

### 3. 异步处理
```java
@Async
public CompletableFuture<List<Double>> createEmbeddingAsync(String text) {
    return CompletableFuture.completedFuture(createEmbedding(text));
}
```

---

## 成本估算

### DeepSeek Embedding 定价

假设每条知识库文档平均 500 字:

- **单条文档**: ~100 tokens
- **向量生成**: $0.0002 / 1K tokens
- **1000 条文档**: 100,000 tokens ≈ $0.02

**成本非常低**,可以忽略不计。

---

## 与 Spring AI 的关系

### Spring AI 自动配置

项目使用了 `spring-ai-starter-model-openai` 依赖:

```xml
<dependency>
    <groupId>org.springframework.ai</groupId>
    <artifactId>spring-ai-starter-model-openai</artifactId>
</dependency>
```

Spring Boot 会自动:
1. 创建 `EmbeddingModel` Bean
2. 配置使用 DeepSeek API
3. 设置 API Key 和 Base URL

### 配置文件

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

---

## 测试用例

### Test 1: 单文本向量
```java
@Test
public void testSingleEmbedding() {
    String text = "测试文本";
    List<Double> vector = embeddingsService.createEmbedding(text);
    
    assertNotNull(vector);
    assertEquals(1536, vector.size());  // DeepSeek 输出 1536 维
}
```

### Test 2: 批量向量
```java
@Test
public void testBatchEmbedding() {
    List<String> texts = List.of("文本 1", "文本 2", "文本 3");
    List<List<Double>> vectors = embeddingsService.createEmbeddings(texts);
    
    assertNotNull(vectors);
    assertEquals(3, vectors.size());
    assertEquals(1536, vectors.get(0).size());
}
```

---

## 后续优化方向

### 1. 向量数据库集成
当前使用 MySQL 存储向量 (JSON 格式),适合开发和测试。

**生产环境建议**:
- Milvus
- Pinecone  
- Weaviate
- Qdrant

### 2. 语义检索
当前使用关键词匹配，未来可以升级为基于向量相似度的语义检索:

```java
// 计算余弦相似度
double similarity = cosineSimilarity(queryVector, docVector);
```

### 3. 混合检索
结合关键词和向量两种方式:

```
最终得分 = 0.3 * 关键词匹配分 + 0.7 * 向量相似度
```

---

## 注意事项

1. **API Key**: 确保 `application.yml` 中配置了有效的 API Key
2. **网络访问**: 需要能访问 DeepSeek API
3. **超时设置**: 建议配置合理的超时时间
4. **错误处理**: 处理 API 调用失败的情况
5. **限流策略**: 避免短时间内大量请求

---

## 相关文件

- [`OpenAIEmbeddingsService.java`](file:///Users/dujf/code/monkey/ai-service/src/main/java/com/echozoo/aiservice/service/OpenAIEmbeddingsService.java) - Embedding 服务实现
- [`KnowledgeService.java`](file:///Users/dujf/code/monkey/ai-service/src/main/java/com/echozoo/aiservice/service/KnowledgeService.java) - 知识库服务
- [`Knowledge.java`](file:///Users/dujf/code/monkey/ai-service/src/main/java/com/echozoo/aiservice/entity/Knowledge.java) - 知识库实体
- [`application.yml`](file:///Users/dujf/code/monkey/ai-service/src/main/resources/application.yml) - 配置文件
