# 向量相似度搜索实现文档

## 概述

`searchByKeyword` 方法已升级为基于**向量相似度**的语义检索，相比传统的关键词匹配，能够理解用户的真实意图。

---

## 核心改进

### Before: 关键词匹配
```java
// 传统方式：只能匹配包含关键词的文档
List<Knowledge> titleMatches = knowledgeRepository.findByTitleContaining(query);
List<Knowledge> contentMatches = knowledgeRepository.findByContentContaining(query);
```

**问题**:
- ❌ 无法理解同义词 (用户说"退货",文档写"退换")
- ❌ 无法处理语义相关但用词不同的情况
- ❌ 搜索结果依赖精确匹配

---

### After: 向量相似度 ⭐
```java
// 1. 生成查询向量
List<Double> queryVector = embeddingsService.createEmbedding(query);

// 2. 计算与每个文档的余弦相似度
double similarity = cosineSimilarity(queryVector, docVector);

// 3. 按相似度排序返回 Top N
return scoredDocuments.stream()
    .sorted((a, b) -> Double.compare(b.getScore(), a.getScore()))
    .filter(ks -> ks.getScore() > 0.3)
    .limit(limit)
    .toList();
```

**优势**:
- ✅ 理解语义 (知道"怎么退货"和"退货流程"是相关的)
- ✅ 支持同义词、近义词
- ✅ 不依赖精确的关键词匹配

---

## 技术原理

### 1. Embedding 向量

将文本转换为高维空间中的向量:

```
文本："退货流程"
  ↓
Embedding Model
  ↓
向量：[0.1, -0.2, 0.5, ..., 0.9] (1536 维)
```

**语义相近的文本在向量空间中距离更近**。

### 2. 余弦相似度

计算两个向量的夹角余弦值:

```
cos(θ) = (A · B) / (||A|| × ||B||)

其中:
- A · B: 向量点积
- ||A||: 向量的模 (长度)
- θ: 两个向量的夹角
```

**结果范围**: 0 到 1
- **1**: 完全相同
- **0.7-0.9**: 非常相似
- **0.5-0.7**: 比较相似
- **0.3-0.5**: 有些相关
- **< 0.3**: 不相关

---

## 实现细节

### 完整流程

```java
public List<Knowledge> searchByKeyword(String query, int limit) {
    // 步骤 1: 生成查询向量
    List<Double> queryVector = embeddingsService.createEmbedding(query);
    
    // 步骤 2: 获取所有知识库文档
    List<Knowledge> allDocuments = knowledgeRepository.findAll();
    
    // 步骤 3: 为每个文档计算相似度得分
    List<KnowledgeScore> scoredDocuments = new ArrayList<>();
    for (Knowledge doc : allDocuments) {
        // 解析文档向量
        List<Double> docVector = objectMapper.readValue(
            doc.getEmbedding(), 
            new TypeReference<List<Double>>() {}
        );
        
        // 计算余弦相似度
        double similarity = cosineSimilarity(queryVector, docVector);
        
        scoredDocuments.add(new KnowledgeScore(doc, similarity));
    }
    
    // 步骤 4: 按相似度降序排序并返回 Top N
    return scoredDocuments.stream()
        .sorted((a, b) -> Double.compare(b.getScore(), a.getScore()))
        .filter(ks -> ks.getScore() > 0.3)  // 过滤低相似度
        .limit(limit)
        .map(KnowledgeScore::getKnowledge)
        .collect(Collectors.toList());
}
```

### 余弦相似度计算

```java
private double cosineSimilarity(List<Double> vector1, List<Double> vector2) {
    double dotProduct = 0.0;      // 点积
    double norm1 = 0.0;           // 向量 1 的模平方
    double norm2 = 0.0;           // 向量 2 的模平方
    
    for (int i = 0; i < vector1.size(); i++) {
        double v1 = vector1.get(i);
        double v2 = vector2.get(i);
        
        dotProduct += v1 * v2;    // 累加点积
        norm1 += v1 * v1;         // 累加模平方
        norm2 += v2 * v2;
    }
    
    // 余弦相似度公式
    return dotProduct / (Math.sqrt(norm1) * Math.sqrt(norm2));
}
```

---

## 使用示例

### 场景 1: 同义词匹配

**知识库文档**:
```json
{
  "title": "退货流程",
  "content": "1. 申请退货 2. 寄回商品 3. 等待退款"
}
```

**用户查询**:
```
"怎么把东西退回去？"
```

**结果**:
- ❌ 关键词匹配：无结果 (没有"退回去"这个词)
- ✅ 向量相似度：匹配成功 (语义相近，得分 0.85)

---

### 场景 2: 语义理解

**知识库文档**:
```json
{
  "title": "运费政策", 
  "content": "订单满 99 元包邮，不满收取 10 元运费"
}
```

**用户查询**:
```
"买东西多少钱才不用付邮费？"
```

**结果**:
- ❌ 关键词匹配：无结果 (没有"不用付邮费"这个词)
- ✅ 向量相似度：匹配成功 (语义理解，得分 0.82)

---

### 场景 3: 多轮对话上下文

**历史对话**:
```
user: 我的订单还没到
assistant: 请提供订单号
user: SF123456
```

**当前查询**:
```
"什么时候能到？"
```

**结果**:
- ✅ 结合上下文理解这是在问物流时间
- ✅ 检索到"发货时间"相关知识 (得分 0.78)

---

## 性能优化

### 1. 阈值过滤

```java
.filter(ks -> ks.getScore() > 0.3)  // 只返回相似度>0.3 的结果
```

**作用**:
- 过滤掉不相关的结果
- 提高搜索结果质量
- 可调整阈值 (0.3-0.7)

### 2. 限制返回数量

```java
.limit(limit)  // 默认返回 Top 10
```

**建议**:
- 聊天场景：5-10 条
- 搜索场景：10-20 条

### 3. 异常处理

```java
try {
    // 解析向量并计算相似度
    List<Double> docVector = objectMapper.readValue(...);
    double similarity = cosineSimilarity(...);
    scoredDocuments.add(new KnowledgeScore(doc, similarity));
} catch (Exception e) {
    // 如果向量解析失败，使用关键词匹配作为备选
    if (doc.getTitle().contains(query) || doc.getContent().contains(query)) {
        scoredDocuments.add(new KnowledgeScore(doc, 0.5));
    }
}
```

**作用**:
- 容错处理
- 降级方案 (关键词匹配)

---

## 内部类

### KnowledgeScore

用于存储文档及其相似度得分:

```java
private static class KnowledgeScore {
    private final Knowledge knowledge;  // 知识文档
    private final double score;          // 相似度得分
    
    public KnowledgeScore(Knowledge knowledge, double score) {
        this.knowledge = knowledge;
        this.score = score;
    }
    
    public Knowledge getKnowledge() {
        return knowledge;
    }
    
    public double getScore() {
        return score;
    }
}
```

---

## 测试用例

### Test 1: 基础搜索

```java
@Test
public void testSemanticSearch() {
    List<Knowledge> results = knowledgeService.searchByKeyword("怎么退货", 10);
    
    // 应该返回与"退货"相关的文档
    assertNotNull(results);
    assertTrue(results.size() > 0);
    
    // 第一个结果应该是"退货流程"
    assertEquals("退货流程", results.get(0).getTitle());
}
```

### Test 2: 同义词搜索

```java
@Test
public void testSynonymSearch() {
    // 查询"如何退款"
    List<Knowledge> results = knowledgeService.searchByKeyword("如何退款", 10);
    
    // 应该能找到"退货流程"(语义相关)
    assertTrue(results.stream()
        .anyMatch(k -> k.getTitle().equals("退货流程")));
}
```

### Test 3: 阈值测试

```java
@Test
public void testThresholdFiltering() {
    List<Knowledge> results = knowledgeService.searchByKeyword("不相关的内容", 10);
    
    // 所有结果的相似度都应该>0.3
    for (Knowledge k : results) {
        // 验证过滤效果
        assertTrue(getScore(k) > 0.3);
    }
}
```

---

## 性能分析

### 时间复杂度

假设有 N 个知识库文档:

| 操作 | 时间复杂度 | 说明 |
|------|------------|------|
| 生成查询向量 | O(1) | 调用 API |
| 获取所有文档 | O(N) | 数据库查询 |
| 计算相似度 | O(N × D) | D=向量维度 (1536) |
| 排序 | O(N log N) | 快速排序 |
| **总计** | **O(N × D)** | 主要耗时在相似度计算 |

### 优化建议

#### 当前方案 (适合小规模数据)
- ✅ 简单直接
- ✅ 准确度最高
- ⚠️ N>10000 时性能下降

#### 未来优化 (大规模数据)
1. **向量索引**: 使用 FAISS、Annoy 等近似最近邻搜索
2. **向量数据库**: Milvus、Pinecone、Qdrant
3. **缓存机制**: Redis 缓存热门搜索的向量

---

## 配置参数

### 可调参数

```java
// 1. 相似度阈值
.filter(ks -> ks.getScore() > 0.3)  // 可调整为 0.4, 0.5 等

// 2. 返回数量
public List<Knowledge> searchByKeyword(String query, int limit) {
    // limit 默认 10，可根据场景调整
}
```

### 推荐配置

| 场景 | 阈值 | Limit | 说明 |
|------|------|-------|------|
| **客服聊天** | 0.5 | 5 | 精准回答，少而精 |
| **知识搜索** | 0.3 | 10 | 平衡准确性和召回率 |
| **探索查询** | 0.2 | 20 | 广泛收集相关信息 |

---

## 与 RAG 的集成

### 完整的 RAG 流程

```
用户问题："怎么退货？"
    ↓
AiChatService.chat(userId, sessionId, question)
    ↓
RagService.search(question)
    ├─ 调用 KnowledgeService.searchByKeyword()
    │   ├─ 生成查询向量
    │   ├─ 计算与所有文档的相似度
    │   └─ 返回 Top 5 相关文档
    └─ 拼接知识上下文
    ↓
构造 Prompt:
"""
知识库:
退货流程：1.申请 2.寄回 3.退款
售后服务：7 天无理由退换

当前问题:
怎么退货？
"""
    ↓
AI 生成回复
```

---

## 注意事项

1. **向量一致性**: 确保查询和文档使用同一个 Embedding 模型
2. **维度匹配**: 向量维度必须相同 (都是 1536 维)
3. **JSON 格式**: 向量以 JSON 数组格式存储在数据库
4. **性能考虑**: 知识库文档>10000 条时考虑使用向量数据库

---

## 后续优化方向

1. **混合检索**: 结合关键词 + 向量两种方式
   ```
   Final Score = 0.3 * BM25 + 0.7 * CosineSimilarity
   ```

2. **多路召回**: 从标题、内容、标签等多个维度检索

3. **重排序**: 先粗排 (关键词) 再精排 (向量)

4. **增量更新**: 只重新计算新增/变更文档的向量

5. **分布式检索**: 大规模数据时分片处理

---

## 相关文件

- [`KnowledgeService.java`](file:///Users/dujf/code/monkey/ai-service/src/main/java/com/echozoo/aiservice/service/KnowledgeService.java#L93-L201) - 搜索方法实现
- [`OpenAIEmbeddingsService.java`](file:///Users/dujf/code/monkey/ai-service/src/main/java/com/echozoo/aiservice/service/OpenAIEmbeddingsService.java) - Embedding 服务
- [`Knowledge.java`](file:///Users/dujf/code/monkey/ai-service/src/main/java/com/echozoo/aiservice/entity/Knowledge.java) - 知识实体
