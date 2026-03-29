package com.echozoo.aiservice.service;

import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.embedding.EmbeddingResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * OpenAI Embeddings 服务
 * 用于生成文本向量
 */
@Service
public class EmbeddingsService {

    @Autowired
    private EmbeddingModel embeddingModel;

    /**
     * 生成文本向量
     * @param text 输入文本
     * @return 向量列表 (Double 类型)
     */
    public List<Double> createEmbedding(String text) {
        // 使用 Spring AI 的 EmbeddingModel 生成向量
        EmbeddingResponse response = embeddingModel.embedForResponse(List.of(text));
        
        // 返回第一个结果的向量 (转换为 Double)
        float[] floats = response.getResult().getOutput();
        List<Double> result = new java.util.ArrayList<>();
        for (float f : floats) {
            result.add((double) f);
        }
        return result;
    }

    /**
     * 批量生成向量
     * @param texts 文本列表
     * @return 向量列表的列表
     */
    public List<List<Double>> createEmbeddings(List<String> texts) {
        EmbeddingResponse response = embeddingModel.embedForResponse(texts);
        
        List<List<Double>> results = new java.util.ArrayList<>();
        for (var result : response.getResults()) {
            float[] floats = result.getOutput();
            List<Double> embedding = new java.util.ArrayList<>();
            for (float f : floats) {
                embedding.add((double) f);
            }
            results.add(embedding);
        }
        return results;
    }
}
