package com.echozoo.aiservice.repository;

import com.echozoo.aiservice.entity.Knowledge;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

/**
 * 知识库数据访问接口
 */
public interface KnowledgeRepository extends JpaRepository<Knowledge, Long> {
    
    /**
     * 根据标题模糊查询
     */
    List<Knowledge> findByTitleContaining(String keyword);
    
    /**
     * 根据内容模糊查询
     */
    List<Knowledge> findByContentContaining(String keyword);
}
