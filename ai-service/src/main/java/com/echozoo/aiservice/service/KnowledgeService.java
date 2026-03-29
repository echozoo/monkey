package com.echozoo.aiservice.service;

import static org.springframework.ai.vectorstore.SimpleVectorStore.EmbeddingMath.cosineSimilarity;

import com.echozoo.aiservice.entity.Knowledge;
import com.echozoo.aiservice.repository.KnowledgeRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.Resource;
import java.util.Arrays;
import lombok.Getter;
import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 知识库服务 (RAG - Retrieval-Augmented Generation)
 */
@Slf4j
@Service
public class KnowledgeService {

    @Autowired
    private KnowledgeRepository knowledgeRepository;

    @Autowired
    private EmbeddingModel embeddingModel;

    @Resource
    private ObjectMapper objectMapper;

    /**
     * 添加文档到知识库
     *
     * @param title   文档标题
     * @param content 文档内容
     */
    @Transactional
    public void addDocument(String title, String content) {
        List<Double> victor = getVictor(content);
        // 1. 生成文本向量
        String embeddingJson;
        try {
            embeddingJson = objectMapper.writeValueAsString(victor);
        } catch (JsonProcessingException e) {
            throw new RuntimeException(e);
        }
        // 2. 转换为 JSON 存储
        // 3. 保存到数据库
        Knowledge doc = new Knowledge();
        doc.setTitle(title);
        doc.setContent(content);
        doc.setEmbedding(embeddingJson);
        knowledgeRepository.save(doc);
    }

    /**
     * 批量添加文档
     *
     * @param documents 文档列表 [{title, content}, ...]
     */
    @Transactional
    public void addDocuments(List<DocumentInput> documents) {
        for (DocumentInput doc : documents) {
            addDocument(doc.getTitle(), doc.getContent());
        }
    }

    /**
     * 删除文档
     *
     * @param id 文档 ID
     */
    @Transactional
    public void removeDocument(Long id) {
        knowledgeRepository.deleteById(id);
    }

    /**
     * 获取所有文档
     *
     * @return 知识库文档列表
     */
    public List<Knowledge> getAllDocuments() {
        return knowledgeRepository.findAll();
    }

    /**
     * 根据 ID 获取文档
     *
     * @param id 文档 ID
     * @return 文档详情
     */
    public Knowledge getDocumentById(Long id) {
        return knowledgeRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("文档不存在：" + id));
    }

    /**
     * 搜索知识库 (基于关键词)
     *
     * @param query 查询文本
     * @param limit 返回数量限制
     * @return 相关知识列表
     */
    public List<String> searchByKeyword(String query, int limit) {
        List<Double> queryEmbedding = getVictor(query);
        // 同时搜索标题和内容
        List<Knowledge> titleMatches = knowledgeRepository.findByTitleContaining(query);
        List<Knowledge> contentMatches = knowledgeRepository.findByContentContaining(query);

         titleMatches.addAll(contentMatches);
        // 合并去重
        // 3. 计算每个文档与查询的相似度得分
        List<KnowledgeScore> scoredDocuments = new java.util.ArrayList<>();
        for (Knowledge doc : titleMatches) {
            try {
                // 解析文档向量
                List<Double> docVector = objectMapper.readValue(
                        doc.getEmbedding(),
                        new TypeReference<>() {
                        }
                );

                // 计算余弦相似度
                double similarity = cosineSimilarity(queryEmbedding, docVector);
                scoredDocuments.add(new KnowledgeScore(doc, similarity));
            } catch (Exception e) {
                log.error("解析文档向量失败，使用关键词匹配作为备选 - 文档 ID: {}, 错误: {}",
                        doc.getId(), e.getMessage());
                // 如果向量解析失败，使用关键词匹配作为备选
                if (doc.getTitle().contains(query) || doc.getContent().contains(query)) {
                    scoredDocuments.add(new KnowledgeScore(doc, 0.5));  // 关键词匹配得分
                }
            }
        }

        // 4. 按相似度降序排序并返回 Top N
        return scoredDocuments.stream()
                .sorted((a, b) -> Double.compare(b.getScore(), a.getScore()))
                .filter(ks -> ks.getScore() > 0.3)  // 过滤低相似度结果
                .limit(limit)
                .map(it -> it.getKnowledge().getContent())
                .collect(Collectors.toList());
    }

    private static @NonNull List<Double> getVictor(String query) {
        return Arrays.stream(query.split(""))
                .map(s -> (double) s.hashCode() % 1000)
                .collect(Collectors.toList());
    }

    /**
     * 输入 DTO
     */
    @Getter
    public static class DocumentInput {

        private String title;
        private String content;

        public void setTitle(String title) {
            this.title = title;
        }

        public void setContent(String content) {
            this.content = content;
        }
    }

    @Getter
    private static class KnowledgeScore {

        private final Knowledge knowledge;
        private final double score;

        public KnowledgeScore(Knowledge knowledge, double score) {
            this.knowledge = knowledge;
            this.score = score;
        }

    }

    // 余弦相似度计算
    public double cosineSimilarity(List<Double> v1, List<Double> v2) {
        double dot = 0, norm1 = 0, norm2 = 0;
        for (int i = 0; i < v1.size(); i++) {
            dot += v1.get(i) * v2.get(i);
            norm1 += Math.pow(v1.get(i), 2);
            norm2 += Math.pow(v2.get(i), 2);
        }
        return dot / (Math.sqrt(norm1) * Math.sqrt(norm2));
    }
}
