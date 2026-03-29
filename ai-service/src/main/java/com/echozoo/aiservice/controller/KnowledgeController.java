package com.echozoo.aiservice.controller;

import com.echozoo.aiservice.entity.Knowledge;
import com.echozoo.aiservice.service.KnowledgeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 知识库管理控制器
 */
@RestController
@RequestMapping("/knowledge")
public class KnowledgeController {

    @Autowired
    private KnowledgeService knowledgeService;

    /**
     * 添加文档到知识库
     * POST /knowledge/add
     */
    @PostMapping("/add")
    public Map<String, Object> addDocument(@RequestBody Map<String, String> request) {
        Map<String, Object> response = new HashMap<>();
        try {
            String title = request.get("title");
            String content = request.get("content");
            
            if (title == null || content == null) {
                response.put("code", 400);
                response.put("message", "标题和内容不能为空");
                return response;
            }
            
            knowledgeService.addDocument(title, content);
            
            response.put("code", 200);
            response.put("message", "添加成功");
        } catch (Exception e) {
            response.put("code", 500);
            response.put("message", "添加失败：" + e.getMessage());
        }
        return response;
    }

    /**
     * 批量添加文档
     * POST /knowledge/batch-add
     */
    @PostMapping("/batch-add")
    public Map<String, Object> batchAddDocuments(@RequestBody List<Map<String, String>> documents) {
        Map<String, Object> response = new HashMap<>();
        try {
            for (Map<String, String> doc : documents) {
                String title = doc.get("title");
                String content = doc.get("content");
                if (title != null && content != null) {
                    knowledgeService.addDocument(title, content);
                }
            }
            
            response.put("code", 200);
            response.put("message", "批量添加成功");
        } catch (Exception e) {
            response.put("code", 500);
            response.put("message", "批量添加失败：" + e.getMessage());
        }
        return response;
    }

    /**
     * 删除文档
     * DELETE /knowledge/{id}
     */
    @DeleteMapping("/{id}")
    public Map<String, Object> removeDocument(@PathVariable Long id) {
        Map<String, Object> response = new HashMap<>();
        try {
            knowledgeService.removeDocument(id);
            response.put("code", 200);
            response.put("message", "删除成功");
        } catch (Exception e) {
            response.put("code", 500);
            response.put("message", "删除失败：" + e.getMessage());
        }
        return response;
    }

    /**
     * 获取所有文档
     * GET /knowledge/list
     */
    @GetMapping("/list")
    public Map<String, Object> getAllDocuments() {
        Map<String, Object> response = new HashMap<>();
        try {
            List<Knowledge> documents = knowledgeService.getAllDocuments();
            response.put("code", 200);
            response.put("message", "success");
            response.put("data", documents);
        } catch (Exception e) {
            response.put("code", 500);
            response.put("message", "获取失败：" + e.getMessage());
        }
        return response;
    }

    /**
     * 根据 ID 获取文档
     * GET /knowledge/{id}
     */
    @GetMapping("/{id}")
    public Map<String, Object> getDocumentById(@PathVariable Long id) {
        Map<String, Object> response = new HashMap<>();
        try {
            Knowledge document = knowledgeService.getDocumentById(id);
            response.put("code", 200);
            response.put("message", "success");
            response.put("data", document);
        } catch (Exception e) {
            response.put("code", 404);
            response.put("message", "文档不存在：" + id);
        }
        return response;
    }

}
