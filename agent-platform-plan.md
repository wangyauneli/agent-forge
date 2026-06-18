# Java 智能体平台 (AgentForge) 项目规划

## 一、项目概述

**项目名称：** AgentForge — 多智能体协作平台  
**定位：** 基于 Java 技术栈的可扩展多智能体协作系统，支持多模型统一接入、工具调用、RAG 知识库、Agent 编排  
**团队规模：** 2-5 人小型团队  

---

## 二、技术架构

### 2.1 整体架构图

```
┌─────────────────────────────────────────────────────────────────┐
│                        前端层 (Vue 3)                            │
│   Chat UI  │  Agent 管理  │  知识库管理  │  工作流编排  │  监控面板  │
└────────────────────────┬────────────────────────────────────────┘
                         │ REST API / WebSocket / SSE
┌────────────────────────▼────────────────────────────────────────┐
│                    API Gateway (Spring Cloud Gateway)            │
│                    认证鉴权 (Spring Security + JWT)               │
└──────┬──────────────┬──────────────┬──────────────┬─────────────┘
       │              │              │              │
┌──────▼──────┐ ┌─────▼──────┐ ┌────▼──────┐ ┌────▼──────────┐
│ 对话服务     │ │ Agent 服务  │ │ 知识库服务 │ │ 工具/插件服务  │
│ (Chat)      │ │ (Agent)    │ │ (RAG)     │ │ (Tool)        │
└──────┬──────┘ └─────┬──────┘ └────┬──────┘ └────┬──────────┘
       │              │              │              │
┌──────▼──────────────▼──────────────▼──────────────▼─────────────┐
│                    AI 核心引擎层 (Spring AI)                      │
│  ┌─────────┐  ┌──────────┐  ┌──────────┐  ┌───────────────┐   │
│  │ 多模型   │  │ 工具调用  │  │ RAG 引擎 │  │ Agent 编排引擎 │   │
│  │ 适配器   │  │ Framework│  │          │  │               │   │
│  └────┬────┘  └────┬─────┘  └────┬─────┘  └───────┬───────┘   │
└───────┼────────────┼──────────────┼────────────────┼────────────┘
        │            │              │                │
   ┌────▼────┐  ┌────▼─────┐  ┌────▼──────┐  ┌─────▼────────┐
   │ LLM API │  │ MCP 服务 │  │ 向量数据库 │  │ 消息队列     │
   │ 多供应商 │  │ 工具发现  │  │ (Milvus/  │  │ (RabbitMQ/  │
   │         │  │          │  │  Qdrant)  │  │  Kafka)      │
   └─────────┘  └──────────┘  └───────────┘  └──────────────┘
```

### 2.2 技术栈选型

| 层次 | 技术选型 | 版本 | 说明 |
|------|---------|------|------|
| **语言** | Java | 21 LTS | 虚拟线程、Record、Pattern Matching |
| **框架** | Spring Boot | 3.4.x | 主框架 |
| **AI 框架** | Spring AI | 1.0.x | 官方 AI 集成框架，统一 LLM 抽象 |
| **AI 补充** | LangChain4j | 0.36.x | 补充 Agent 编排能力 |
| **向量数据库** | Milvus / Qdrant | - | 生产级向量检索（开发环境用内嵌 Chroma） |
| **关系数据库** | PostgreSQL + pgvector | 16+ | 业务数据 + 轻量向量 |
| **缓存** | Redis | 7.x | 会话缓存、分布式锁 |
| **消息队列** | RabbitMQ | 3.13+ | Agent 间异步通信 |
| **API 文档** | SpringDoc (OpenAPI 3) | 2.x | 自动 API 文档 |
| **容器化** | Docker + Docker Compose | - | 一键部署 |
| **前端** | Vue 3 + Element Plus | - | Chat UI + 管理界面 |
| **构建工具** | Maven (多模块) | 3.9+ | 依赖管理 |

---

## 三、模块设计

### 3.1 Maven 多模块结构

```
agentforge/
├── pom.xml                          # 父 POM
├── agentforge-common/               # 公共模块（工具类、常量、异常）
├── agentforge-model/                # 实体、DTO、枚举定义
├── agentforge-dao/                  # 数据访问层 (MyBatis-Plus / JPA)
├── agentforge-ai/                   # AI 核心引擎（模型适配、工具调用、RAG）
├── agentforge-agent/                # Agent 运行时（编排、调度、记忆）
├── agentforge-chat/                 # 对话服务
├── agentforge-knowledge/            # 知识库服务（文档解析、向量化、检索）
├── agentforge-tool/                 # 工具/插件服务（MCP Server）
├── agentforge-gateway/              # API 网关 + 认证
├── agentforge-web/                  # 主启动模块 (Spring Boot Application)
├── agentforge-monitor/              # 监控与可观测性
└── agentforge-ui/                   # 前端 (Vue 3)
```

### 3.2 核心模块详细设计

#### 模块 1：agentforge-ai — AI 核心引擎

**职责：** 多模型统一接入、工具调用框架、RAG 引擎

```
agentforge-ai/
├── src/main/java/com/agentforge/ai/
│   ├── model/                       # 模型抽象
│   │   ├── LlmProvider.java         # LLM 供应商接口
│   │   ├── ChatMessage.java         # 统一消息模型
│   │   └── ModelConfig.java         # 模型配置
│   ├── adapter/                     # 多模型适配器
│   │   ├── OpenAiAdapter.java
│   │   ├── ClaudeAdapter.java
│   │   ├── QwenAdapter.java         # 通义千问
│   │   ├── DeepSeekAdapter.java
│   │   └── OllamaAdapter.java       # 本地模型
│   ├── tool/                        # 工具调用框架
│   │   ├── ToolDefinition.java      # 工具定义
│   │   ├── ToolExecutor.java        # 工具执行器
│   │   ├── ToolRegistry.java        # 工具注册中心
│   │   └── McpToolProvider.java     # MCP 协议工具发现
│   ├── rag/                         # RAG 引擎
│   │   ├── DocumentParser.java      # 文档解析（PDF/Word/Markdown）
│   │   ├── TextSplitter.java        # 文本分块
│   │   ├── EmbeddingService.java    # 向量化服务
│   │   └── RetrievalService.java    # 检索服务
│   └── memory/                      # 记忆管理
│       ├── ChatMemory.java          # 对话记忆
│       ├── SummaryMemory.java       # 摘要记忆
│       └── VectorMemory.java        # 向量记忆
└── src/main/resources/
    └── prompts/                     # Prompt 模板
```

**关键设计 — 多模型统一接口：**

```java
public interface LlmProvider {
    /** 供应商名称 */
    String name();
    
    /** 同步调用 */
    ChatResponse chat(ChatRequest request);
    
    /** 流式调用 */
    Flux<ChatChunk> stream(ChatRequest request);
    
    /** 工具调用 */
    ChatResponse chatWithTools(ChatRequest request, List<ToolDefinition> tools);
    
    /** 向量化 */
    float[] embed(String text);
}
```

#### 模块 2：agentforge-agent — Agent 运行时

**职责：** Agent 定义、多 Agent 编排、任务调度

```
agentforge-agent/
├── src/main/java/com/agentforge/agent/
│   ├── core/                        # Agent 核心
│   │   ├── Agent.java               # Agent 接口
│   │   ├── AgentContext.java         # Agent 上下文
│   │   ├── AgentMessage.java         # Agent 消息
│   │   └── BaseAgent.java           # 基础实现
│   ├── builtin/                     # 内置 Agent
│   │   ├── ChatAgent.java           # 对话 Agent
│   │   ├── ReActAgent.java          # ReAct 推理 Agent
│   │   ├── PlanAgent.java           # 规划 Agent
│   │   └── ToolAgent.java           # 工具调用 Agent
│   ├── orchestration/               # 编排引擎
│   │   ├── AgentOrchestrator.java   # 编排器接口
│   │   ├── SequentialOrchestrator.java   # 顺序执行
│   │   ├── ParallelOrchestrator.java     # 并行执行
│   │   ├── HierarchicalOrchestrator.java # 层级编排（主管-工人）
│   │   └── WorkflowDefinition.java       # 工作流定义
│   ├── communication/               # Agent 间通信
│   │   ├── MessageBus.java          # 消息总线
│   │   ├── AgentChannel.java        # 通信频道
│   │   └── SharedMemory.java        # 共享记忆
│   └── store/                       # Agent 持久化
│       ├── AgentStore.java          # Agent 状态存储
│       └── ConversationStore.java   # 对话历史存储
```

**关键设计 — 多 Agent 编排：**

```java
// 层级编排模式：Supervisor 分配任务给 Worker Agents
public class HierarchicalOrchestrator implements AgentOrchestrator {
    
    @Override
    public OrchestratorResult run(WorkflowDefinition workflow, String userInput) {
        // 1. Supervisor Agent 分析任务，拆分子任务
        List<SubTask> subTasks = supervisorAgent.plan(userInput);
        
        // 2. 并行分配给 Worker Agents
        List<AgentResult> results = subTasks.parallelStream()
            .map(task -> workerPool.execute(task))
            .toList();
        
        // 3. Supervisor 汇总结果
        return supervisorAgent.synthesize(results);
    }
}
```

#### 模块 3：agentforge-knowledge — 知识库服务

**职责：** 文档管理、向量化、RAG 检索

```
agentforge-knowledge/
├── src/main/java/com/agentforge/knowledge/
│   ├── document/                    # 文档管理
│   │   ├── DocumentService.java     # 文档 CRUD
│   │   ├── DocumentParser.java      # 解析器接口
│   │   ├── PdfParser.java           # PDF 解析
│   │   ├── MarkdownParser.java      # Markdown 解析
│   │   └── WordParser.java          # Word 解析
│   ├── chunk/                       # 分块策略
│   │   ├── TextSplitter.java        # 分块接口
│   │   ├── RecursiveSplitter.java   # 递归分块
│   │   ├── SemanticSplitter.java    # 语义分块
│   │   └── ChunkMetadata.java       # 分块元数据
│   ├── embedding/                   # 向量化
│   │   ├── EmbeddingService.java    # Embedding 接口
│   │   └── BatchEmbeddingService.java # 批量向量化
│   ├── store/                       # 向量存储
│   │   ├── VectorStoreService.java  # 向量存储抽象
│   │   ├── MilvusStore.java         # Milvus 实现
│   │   └── QdrantStore.java         # Qdrant 实现
│   └── retrieval/                   # 检索策略
│       ├── RetrievalStrategy.java   # 检索策略接口
│       ├── SimilarityRetrieval.java # 相似度检索
│       ├── HybridRetrieval.java     # 混合检索（向量+关键词）
│       └── RerankRetrieval.java     # 重排序检索
```

---

## 四、数据库设计

### 4.1 核心表结构

```sql
-- Agent 定义表
CREATE TABLE agent_definition (
    id              BIGSERIAL PRIMARY KEY,
    agent_id        VARCHAR(64) UNIQUE NOT NULL,
    name            VARCHAR(128) NOT NULL,
    description     TEXT,
    agent_type      VARCHAR(32) NOT NULL,       -- CHAT/REACT/PLAN/TOOL/CUSTOM
    system_prompt   TEXT NOT NULL,
    model_config    JSONB,                       -- 使用的模型配置
    tool_ids        VARCHAR(1024)[],             -- 绑定的工具ID列表
    knowledge_ids   VARCHAR(1024)[],             -- 绑定的知识库ID列表
    config          JSONB,                       -- 其他配置（温度、max_tokens等）
    status          SMALLINT DEFAULT 1,
    created_at      TIMESTAMP DEFAULT NOW(),
    updated_at      TIMESTAMP DEFAULT NOW()
);

-- 对话会话表
CREATE TABLE conversation (
    id              BIGSERIAL PRIMARY KEY,
    conversation_id VARCHAR(64) UNIQUE NOT NULL,
    user_id         VARCHAR(64) NOT NULL,
    agent_id        VARCHAR(64) NOT NULL,
    title           VARCHAR(256),
    metadata        JSONB,
    status          SMALLINT DEFAULT 1,
    created_at      TIMESTAMP DEFAULT NOW(),
    updated_at      TIMESTAMP DEFAULT NOW()
);

-- 对话消息表
CREATE TABLE chat_message (
    id              BIGSERIAL PRIMARY KEY,
    conversation_id VARCHAR(64) NOT NULL,
    role            VARCHAR(16) NOT NULL,        -- USER/ASSISTANT/SYSTEM/TOOL
    content         TEXT NOT NULL,
    tool_calls      JSONB,                       -- 工具调用信息
    token_count     INTEGER,
    model           VARCHAR(64),
    created_at      TIMESTAMP DEFAULT NOW()
);

-- 知识库表
CREATE TABLE knowledge_base (
    id              BIGSERIAL PRIMARY KEY,
    kb_id           VARCHAR(64) UNIQUE NOT NULL,
    name            VARCHAR(128) NOT NULL,
    description     TEXT,
    embedding_model VARCHAR(64),                 -- 使用的 Embedding 模型
    vector_store    VARCHAR(64),                 -- 向量存储类型
    chunk_size      INTEGER DEFAULT 512,
    chunk_overlap   INTEGER DEFAULT 64,
    doc_count       INTEGER DEFAULT 0,
    status          SMALLINT DEFAULT 1,
    created_at      TIMESTAMP DEFAULT NOW()
);

-- 知识文档表
CREATE TABLE knowledge_document (
    id              BIGSERIAL PRIMARY KEY,
    kb_id           VARCHAR(64) NOT NULL,
    doc_id          VARCHAR(64) UNIQUE NOT NULL,
    file_name       VARCHAR(256) NOT NULL,
    file_type       VARCHAR(16),
    file_size       BIGINT,
    chunk_count     INTEGER DEFAULT 0,
    status          SMALLINT DEFAULT 0,          -- 0=待处理 1=处理中 2=已完成 3=失败
    error_message   TEXT,
    created_at      TIMESTAMP DEFAULT NOW()
);

-- 工具定义表
CREATE TABLE tool_definition (
    id              BIGSERIAL PRIMARY KEY,
    tool_id         VARCHAR(64) UNIQUE NOT NULL,
    name            VARCHAR(128) NOT NULL,
    description     TEXT,
    tool_type       VARCHAR(32) NOT NULL,        -- BUILTIN/HTTP/MCP/SCRIPT
    parameters      JSONB,                       -- 参数 Schema (JSON Schema)
    endpoint        VARCHAR(512),                -- HTTP 端点或 MCP Server 地址
    auth_config     JSONB,                       -- 认证配置
    status          SMALLINT DEFAULT 1,
    created_at      TIMESTAMP DEFAULT NOW()
);

-- Agent 编排工作流表
CREATE TABLE workflow_definition (
    id              BIGSERIAL PRIMARY KEY,
    workflow_id     VARCHAR(64) UNIQUE NOT NULL,
    name            VARCHAR(128) NOT NULL,
    description     TEXT,
    workflow_type   VARCHAR(32) NOT NULL,        -- SEQUENTIAL/PARALLEL/HIERARCHICAL
    dag_config      JSONB NOT NULL,              -- DAG 定义（节点、边、条件）
    status          SMALLINT DEFAULT 1,
    created_at      TIMESTAMP DEFAULT NOW()
);
```

---

## 五、API 设计

### 5.1 核心 API 列表

| 模块 | API | Method | 路径 | 说明 |
|------|-----|--------|------|------|
| 对话 | 发送消息 | POST | `/api/chat/send` | 发送消息（支持 SSE 流式） |
| 对话 | 创建会话 | POST | `/api/chat/conversations` | 创建新对话 |
| 对话 | 历史记录 | GET | `/api/chat/conversations/{id}/messages` | 获取对话历史 |
| Agent | 创建 Agent | POST | `/api/agents` | 创建 Agent 定义 |
| Agent | 列表 | GET | `/api/agents` | Agent 列表 |
| Agent | 执行 | POST | `/api/agents/{id}/run` | 运行 Agent |
| 知识库 | 创建知识库 | POST | `/api/knowledge/bases` | 创建知识库 |
| 知识库 | 上传文档 | POST | `/api/knowledge/bases/{id}/documents` | 上传文档 |
| 知识库 | 检索 | POST | `/api/knowledge/bases/{id}/search` | 知识检索 |
| 工具 | 注册工具 | POST | `/api/tools` | 注册工具 |
| 工具 | 列表 | GET | `/api/tools` | 工具列表 |
| 工作流 | 创建工作流 | POST | `/api/workflows` | 创建编排工作流 |
| 工作流 | 执行 | POST | `/api/workflows/{id}/run` | 运行工作流 |

---

## 六、开发计划（按迭代）

### 迭代 1：基础框架搭建（第 1-2 周）

| 任务 | 详情 | 产出 |
|------|------|------|
| T1.1 | 项目初始化：Maven 多模块、父 POM、依赖管理 | 项目骨架 |
| T1.2 | 公共模块：统一响应、异常处理、工具类 | agentforge-common |
| T1.3 | 数据模型：实体类、DTO、枚举 | agentforge-model |
| T1.4 | 数据库初始化：建表 SQL、MyBatis-Plus 配置 | agentforge-dao |
| T1.5 | Spring Boot 启动模块配置 | agentforge-web |
| T1.6 | Docker Compose 环境（PostgreSQL、Redis、Milvus） | docker-compose.yml |
| T1.7 | 基础 API：健康检查、Swagger 文档 | 可访问的 API 服务 |

### 迭代 2：AI 核心引擎（第 3-4 周）

| 任务 | 详情 | 产出 |
|------|------|------|
| T2.1 | Spring AI 集成：ChatModel、EmbeddingModel 配置 | AI 基础能力 |
| T2.2 | 多模型适配器：OpenAI / Claude / DeepSeek / Ollama | LlmProvider 实现 |
| T2.3 | 模型路由：根据配置自动切换 LLM 供应商 | ModelRouter |
| T2.4 | 流式输出：SSE 支持 | 流式对话 API |
| T2.5 | 对话记忆：短期记忆 + 滑动窗口 | ChatMemory |
| T2.6 | Prompt 模板引擎：系统提示词管理 | PromptTemplate |

### 迭代 3：知识库 & RAG（第 5-6 周）

| 任务 | 详情 | 产出 |
|------|------|------|
| T3.1 | 文档解析：PDF、Markdown、Word、TXT 解析器 | DocumentParser |
| T3.2 | 文本分块：递归分块、语义分块 | TextSplitter |
| T3.3 | Embedding 服务：多 Embedding 模型支持 | EmbeddingService |
| T3.4 | 向量存储：Milvus/Qdrant 集成 | VectorStore |
| T3.5 | RAG 检索：相似度检索 + 混合检索 | RetrievalService |
| T3.6 | 知识库 CRUD API + 文档上传处理 | 知识库 REST API |
| T3.7 | RAG 顾问：对话时自动检索增强 | RagAdvisor |

### 迭代 4：Agent 框架 & 工具调用（第 7-8 周）

| 任务 | 详情 | 产出 |
|------|------|------|
| T4.1 | Agent 核心：Agent 接口、BaseAgent、AgentContext | Agent 框架 |
| T4.2 | 工具调用框架：ToolDefinition、ToolRegistry、ToolExecutor | 工具系统 |
| T4.3 | 内置工具：HTTP 请求、代码执行、文件操作、搜索 | 内置工具集 |
| T4.4 | MCP 协议集成：MCP Client、工具动态发现 | McpToolProvider |
| T4.5 | ReAct Agent：推理-行动循环 | ReActAgent |
| T4.6 | Agent CRUD API | Agent 管理 API |

### 迭代 5：多 Agent 编排（第 9-10 周）

| 任务 | 详情 | 产出 |
|------|------|------|
| T5.1 | 消息总线：Agent 间异步通信 | MessageBus |
| T5.2 | 顺序编排：链式 Agent 调用 | SequentialOrchestrator |
| T5.3 | 并行编排：多 Agent 同时执行 | ParallelOrchestrator |
| T5.4 | 层级编排：Supervisor-Worker 模式 | HierarchicalOrchestrator |
| T5.5 | 工作流可视化定义（JSON DSL） | WorkflowDSL |
| T5.6 | 工作流 CRUD + 执行 API | 工作流 API |

### 迭代 6：前端 & 联调（第 11-12 周）

| 任务 | 详情 | 产出 |
|------|------|------|
| T6.1 | 前端项目初始化：Vue 3 + Element Plus + Vite | 前端骨架 |
| T6.2 | Chat UI：对话界面、流式显示、Markdown 渲染 | 聊天页面 |
| T6.3 | Agent 管理：创建/编辑 Agent、配置系统提示词 | Agent 管理页 |
| T6.4 | 知识库管理：文档上传、知识库列表 | 知识库管理页 |
| T6.5 | 工具管理：工具注册、测试 | 工具管理页 |
| T6.6 | 工作流编排：可视化 DAG 编辑器 | 工作流编辑页 |
| T6.7 | 端到端联调、Bug 修复 | 可演示系统 |

---

## 七、关键技术要点

### 7.1 Spring AI 核心集成

```yaml
# application.yml
spring:
  ai:
    openai:
      api-key: ${OPENAI_API_KEY}
      base-url: https://api.openai.com
    anthropic:
      api-key: ${ANTHROPIC_API_KEY}
    vectorstore:
      milvus:
        host: localhost
        port: 19530
        collection-name: agentforge
```

### 7.2 MCP 协议集成

```java
// MCP 工具发现与调用
@Service
public class McpToolProvider {
    
    private final McpClient mcpClient;
    
    /** 连接 MCP Server 并发现工具 */
    public List<ToolDefinition> discoverTools(String mcpServerUrl) {
        return mcpClient.connect(mcpServerUrl)
            .listTools()
            .map(this::convertToToolDefinition)
            .toList();
    }
    
    /** 通过 MCP 协议调用工具 */
    public Object executeMcpTool(String toolName, Map<String, Object> params) {
        return mcpClient.callTool(toolName, params);
    }
}
```

### 7.3 流式对话 SSE

```java
@RestController
@RequestMapping("/api/chat")
public class ChatController {
    
    @PostMapping(value = "/send", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<ChatChunk>> streamChat(@RequestBody ChatRequest request) {
        return chatService.stream(request)
            .map(chunk -> ServerSentEvent.builder(chunk)
                .event("message")
                .build());
    }
}
```

---

## 八、部署架构

```
┌──────────────────────────────────────────────┐
│              Docker Compose                   │
│                                              │
│  ┌──────────┐  ┌──────────┐  ┌──────────┐  │
│  │ Nginx    │  │ AgentForge│  │ Vue UI   │  │
│  │ (反向代理)│  │ (Java App)│  │ (Node)   │  │
│  └──────────┘  └────┬─────┘  └──────────┘  │
│                     │                        │
│  ┌──────────┐  ┌────▼─────┐  ┌──────────┐  │
│  │PostgreSQL│  │  Redis   │  │  Milvus  │  │
│  │+pgvector │  │          │  │          │  │
│  └──────────┘  └──────────┘  └──────────┘  │
│                                              │
│  ┌──────────┐  ┌──────────┐                 │
│  │RabbitMQ  │  │ MinIO    │                 │
│  │          │  │ (文件存储)│                 │
│  └──────────┘  └──────────┘                 │
└──────────────────────────────────────────────┘
```

---

## 九、风险与应对

| 风险 | 影响 | 应对措施 |
|------|------|----------|
| LLM API 不稳定 | 对话服务不可用 | 多模型 fallback 机制 + 本地 Ollama 兜底 |
| 向量检索性能 | 知识库检索慢 | 分层索引 + 缓存热门查询 |
| Agent 编排复杂度 | 调试困难 | 完善日志追踪 + 可视化执行过程 |
| Token 成本 | 运营成本高 | Token 用量监控 + 缓存 + Prompt 优化 |
| 安全风险 | Prompt 注入 | 输入过滤 + 输出审查 + 权限隔离 |

---

## 十、项目里程碑

| 里程碑 | 时间 | 交付物 |
|--------|------|--------|
| M1 - 基础可运行 | 第 2 周末 | 项目骨架 + Docker 环境 + 健康检查 |
| M2 - 能对话 | 第 4 周末 | 多模型对话 + 流式输出 + 记忆 |
| M3 - 有知识 | 第 6 周末 | 知识库 + RAG 检索增强 |
| M4 - 会用工具 | 第 8 周末 | Agent + 工具调用 + MCP |
| M5 - 多Agent协作 | 第 10 周末 | 多 Agent 编排 + 工作流 |
| M6 - 可演示 | 第 12 周末 | 完整前后端 + 联调通过 |
