-- AgentForge Database Initialization
CREATE EXTENSION IF NOT EXISTS vector;

-- Knowledge base tables
CREATE TABLE IF NOT EXISTS knowledge_base (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    description TEXT,
    document_count INT DEFAULT 0,
    embedding_model VARCHAR(100),
    status VARCHAR(20) DEFAULT 'ACTIVE',
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    update_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    deleted INT DEFAULT 0
);

CREATE TABLE IF NOT EXISTS document (
    id BIGSERIAL PRIMARY KEY,
    knowledge_base_id BIGINT REFERENCES knowledge_base(id),
    file_name VARCHAR(500) NOT NULL,
    file_type VARCHAR(50),
    file_size BIGINT,
    chunk_count INT DEFAULT 0,
    status VARCHAR(20) DEFAULT 'UPLOADING',
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    update_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    deleted INT DEFAULT 0
);

CREATE TABLE IF NOT EXISTS document_chunk (
    id BIGSERIAL PRIMARY KEY,
    document_id BIGINT REFERENCES document(id),
    content TEXT NOT NULL,
    embedding vector(1536),
    chunk_index INT,
    metadata JSONB,
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_chunk_embedding ON document_chunk USING ivfflat (embedding vector_cosine_ops) WITH (lists = 100);

-- Business data tables
CREATE TABLE IF NOT EXISTS payment_order (
    id BIGSERIAL PRIMARY KEY,
    order_no VARCHAR(64) UNIQUE NOT NULL,
    amount DECIMAL(18,2) NOT NULL,
    currency VARCHAR(10) DEFAULT 'CNY',
    payer_name VARCHAR(255),
    payer_account VARCHAR(64),
    payee_name VARCHAR(255),
    payee_account VARCHAR(64),
    bank_code VARCHAR(20),
    status VARCHAR(20) DEFAULT 'PENDING',
    error_message TEXT,
    retry_count INT DEFAULT 0,
    completed_time TIMESTAMP,
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    update_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    deleted INT DEFAULT 0
);

CREATE TABLE IF NOT EXISTS agent_config (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    description TEXT,
    system_prompt TEXT,
    model_id VARCHAR(100),
    temperature DECIMAL(3,2) DEFAULT 0.70,
    max_tokens INT DEFAULT 4096,
    tools JSONB,
    knowledge_base_ids JSONB,
    status VARCHAR(20) DEFAULT 'ACTIVE',
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    update_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    deleted INT DEFAULT 0
);

CREATE TABLE IF NOT EXISTS chat_message (
    id BIGSERIAL PRIMARY KEY,
    conversation_id VARCHAR(64) NOT NULL,
    role VARCHAR(20) NOT NULL,
    content TEXT NOT NULL,
    token_count INT,
    agent_id BIGINT,
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    update_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    deleted INT DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_chat_conversation ON chat_message(conversation_id);

-- Seed data: sample payment orders
INSERT INTO payment_order (order_no, amount, currency, payer_name, payer_account, payee_name, payee_account, bank_code, status, error_message, retry_count) VALUES
('PAY20240101001', 150000.00, 'CNY', '深圳科技有限公司', '6222021234567890001', '北京贸易公司', '6222029876543210001', 'ICBC', 'TIMEOUT', '银行响应超时', 2),
('PAY20240101002', 88000.50, 'CNY', '上海电子商务公司', '6222021234567890002', '广州物流集团', '6222029876543210002', 'CCB', 'SUCCESS', NULL, 0),
('PAY20240101003', 250000.00, 'CNY', '杭州智能科技', '6222021234567890003', '成都投资公司', '6222029876543210003', 'BOC', 'FAILED', '余额不足', 1),
('PAY20240101004', 32000.00, 'CNY', '南京软件公司', '6222021234567890004', '武汉咨询公司', '6222029876543210004', 'ABC', 'PROCESSING', NULL, 0),
('PAY20240101005', 500000.00, 'CNY', '天津制造集团', '6222021234567890005', '重庆能源公司', '6222029876543210005', 'BOCOM', 'PENDING', NULL, 0);

-- Seed data: default agent config
INSERT INTO agent_config (name, description, system_prompt, model_id, temperature, max_tokens, tools, knowledge_base_ids, status) VALUES
('银企运维专家', 'Enterprise banking operations specialist agent', 'You are an expert in enterprise banking operations (银企直联). You help diagnose payment issues, query bank statuses, analyze logs, and perform automated fixes. Always be precise and professional.', 'gpt-4o-mini', 0.70, 4096, '["diagnose_payment","query_bank_status","sync_payment_status","resend_failed_message","get_payment_details"]', '[]', 'ACTIVE');

-- =============================================================
-- Knowledge Harness: Chunk-level permissions + FAQ
-- =============================================================

-- Drop old simple document table, replace with chunk-based architecture
DROP TABLE IF EXISTS document_chunk CASCADE;

CREATE TABLE IF NOT EXISTS document_chunk (
    id BIGSERIAL PRIMARY KEY,
    document_id BIGINT REFERENCES document(id) ON DELETE CASCADE,
    knowledge_base_id BIGINT REFERENCES knowledge_base(id),
    content TEXT NOT NULL,
    section_title VARCHAR(500),
    chunk_index INT DEFAULT 0,
    permission VARCHAR(20) DEFAULT 'INTERNAL',  -- PUBLIC / INTERNAL / SECRET
    metadata JSONB,
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    deleted INT DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_chunk_doc ON document_chunk(document_id);
CREATE INDEX IF NOT EXISTS idx_chunk_kb ON document_chunk(knowledge_base_id);
CREATE INDEX IF NOT EXISTS idx_chunk_permission ON document_chunk(permission);

-- Full-text search index (BM25 via PostgreSQL tsvector)
CREATE INDEX IF NOT EXISTS idx_chunk_fts ON document_chunk USING gin(to_tsvector('simple', content));

-- Vector index (pgvector, for semantic search)
CREATE INDEX IF NOT EXISTS idx_chunk_embedding ON document_chunk USING ivfflat (embedding vector_cosine_ops) WITH (lists = 100);

-- FAQ table
CREATE TABLE IF NOT EXISTS faq_entry (
    id BIGSERIAL PRIMARY KEY,
    knowledge_base_id BIGINT REFERENCES knowledge_base(id),
    question TEXT NOT NULL,
    answer TEXT NOT NULL,
    keywords TEXT,
    sort_order INT DEFAULT 0,
    hit_count INT DEFAULT 0,
    status VARCHAR(20) DEFAULT 'ACTIVE',
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    update_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    deleted INT DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_faq_kb ON faq_entry(knowledge_base_id);
CREATE INDEX IF NOT EXISTS idx_faq_keywords ON faq_entry USING gin(to_tsvector('simple', keywords));

-- Seed FAQ data
INSERT INTO faq_entry (knowledge_base_id, question, answer, keywords, sort_order) VALUES
(1, '付款超时怎么办', '付款超时通常是银行系统繁忙导致。建议：1）等待5分钟后查看付款状态是否已更新；2）如仍为超时状态，可尝试重新发起付款；3）如多次超时，请联系银行确认银企直联通道是否正常。', '付款超时 超时 银行响应慢', 1),
(1, '付款失败是什么原因', '付款失败可能原因：1）账户余额不足；2）收款账户信息有误；3）银行系统维护中；4）超过单笔/日累计限额。请根据错误提示逐一排查，或联系银行客服获取具体失败原因。', '付款失败 支付失败 交易失败', 2),
(1, '如何查询付款状态', '您可以在"付款管理"页面找到对应的付款单，查看最新状态。如果状态长时间未更新，可以使用"状态同步"功能从银行重新获取最新状态。', '查询状态 状态查询 付款状态', 3),
(1, '银行系统维护时间', '各银行银企直联系统通常在以下时间段进行维护：工作日22:00-次日06:00，周末可能有不定期维护。维护期间付款功能暂停，建议提前安排付款计划。', '银行维护 维护时间 系统维护', 4),
(1, '如何添加新的付款银行', '添加新银行需要：1）在"银行管理"中选择银行；2）配置银企直联参数（前置机地址、证书等）；3）进行连通性测试；4）测试通过后启用。详细步骤请参考《银企直联接入指南》。', '添加银行 新增银行 银行接入', 5);

-- Seed sample wiki document chunks (simulating wiki knowledge)
INSERT INTO document (knowledge_base_id, file_name, file_type, file_size, content, chunk_count, status) VALUES
(1, '银企直联运维手册.pdf', 'application/pdf', 50000, '银企直联运维手册（包含常见故障处理、日常巡检、应急方案等内容）', 10, 'READY');

INSERT INTO document_chunk (document_id, knowledge_base_id, content, section_title, chunk_index, permission) VALUES
(1, 1, '付款超时是银企直联最常见的问题之一。当付款请求发送后，如果在指定时间内未收到银行返回的处理结果，系统会将该笔付款标记为超时状态。超时的常见原因包括：银行系统繁忙、网络延迟、前置机连接异常等。', '付款超时处理', 0, 'PUBLIC'),
(1, 1, '处理付款超时的标准流程：1）首先确认银行系统是否正常运行；2）检查前置机日志，确认请求是否成功发送到银行；3）如果请求已发送但无响应，等待5分钟后重新查询状态；4）如果前置机连接异常，检查网络和前置机服务状态。', '付款超时处理', 1, 'PUBLIC'),
(1, 1, '当付款状态长时间处于"处理中"时，可以通过状态同步接口向银行发起主动查询。状态同步会向银行发送查询请求，获取该笔付款的最新处理状态。注意：部分银行对状态同步有频率限制，建议间隔不低于30秒。', '状态同步操作', 2, 'PUBLIC'),
(1, 1, '对于同步失败的情况，系统内部会根据错误类型进行分类处理：超时类错误自动重试最多3次，参数类错误直接标记失败，系统类错误进入人工处理队列。重试间隔采用指数退避策略。', '重试机制说明', 3, 'INTERNAL'),
(1, 1, '银企直联通道采用长连接+短连接混合模式。长连接用于实时接收银行推送的交易通知，短连接用于主动发起查询和交易请求。通道状态监控通过心跳检测实现，每30秒一次。', '通道架构', 4, 'SECRET');
