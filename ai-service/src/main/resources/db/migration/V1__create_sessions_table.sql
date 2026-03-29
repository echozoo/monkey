-- 会话管理功能数据库表结构
-- 基于 H2 Database (开发环境)

-- 创建会话表
CREATE TABLE IF NOT EXISTS sessions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL COMMENT '用户 ID',
    title VARCHAR(200) COMMENT '会话标题',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间'
);

-- 为 chat_messages 表添加 session_id 字段 (如果还没有的话)
-- ALTER TABLE chat_messages ADD COLUMN IF NOT EXISTS session_id BIGINT NOT NULL COMMENT '会话 ID';

-- 创建索引提升查询性能
CREATE INDEX IF NOT EXISTS idx_sessions_user_id ON sessions(user_id);
CREATE INDEX IF NOT EXISTS idx_chat_messages_session_id ON chat_messages(session_id);
CREATE INDEX IF NOT EXISTS idx_chat_messages_user_id ON chat_messages(user_id);

-- 插入测试数据
INSERT INTO sessions (user_id, title) VALUES 
    (1, '第一次咨询'),
    (1, '订单问题'),
    (2, '物流查询');
