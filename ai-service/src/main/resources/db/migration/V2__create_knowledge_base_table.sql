-- 知识库功能数据库表结构

-- 创建知识库表
CREATE TABLE IF NOT EXISTS knowledge_base (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键 ID',
    title VARCHAR(200) NOT NULL COMMENT '文档标题',
    content TEXT NOT NULL COMMENT '文档内容',
    embedding_json LONGTEXT COMMENT '文本向量 (JSON 格式)',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX idx_title (title),
    FULLTEXT INDEX idx_content (content)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='知识库表';

-- 插入测试数据
INSERT INTO knowledge_base (title, content) VALUES 
('退货流程', '1. 在订单页面申请退货 2. 寄回商品 3. 等待仓库验收后退款'),
('发货时间', '工作日 24 小时内发货，节假日顺延。默认使用顺丰快递'),
('运费政策', '订单满 99 元包邮，不满收取 10 元运费。退换货非质量问题运费自理'),
('售后服务', '7 天无理由退换货，商品质量问题我们承担运费'),
('发票说明', '支持电子发票和纸质发票，下单时可选择发票类型');
