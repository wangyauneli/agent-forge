# AgentForge — 多智能体协作平台 (v2.0 Harness 架构)

> **Java 做能力底座，Python 做智能大脑，Harness 思想驱动 Agent 自主决策**

## 架构概览

```
┌──────────────────────────────────────────────────────────┐
│               前端层 (Vue 3 + Element Plus)                │
│      Chat UI │ Agent管理 │ 知识库 │ 工具管理 │ 监控         │
└─────────────────────┬────────────────────────────────────┘
                      │ REST / SSE
┌─────────────────────▼────────────────────────────────────┐
│            API Gateway (Spring Cloud Gateway)             │
└───────┬─────────────────────────┬────────────────────────┘
        │                         │
┌───────▼──────────┐    ┌────────▼─────────────────┐
│  Java 能力底座    │    │  Python Agent Harness    │
│  Spring Boot 3   │◄──►│  FastAPI + LLM Loop      │
│                  │MCP │                          │
│  • 银企工具服务    │    │  ┌─ Tool Registry ────┐  │
│  • 知识库服务      │    │  │ bank_tools         │  │
│  • 数据服务       │    │  │ knowledge_tools    │  │
│                  │    │  │ (注册新工具即扩展)    │  │
│                  │    │  └────────────────────┘  │
│                  │    │  ┌─ Knowledge Layer ──┐  │
│                  │    │  │ FAQ → BM25 → Vector│  │
│                  │    │  │ (三级分层检索)       │  │
│                  │    │  └────────────────────┘  │
│                  │    │  ┌─ Safety Layer ────┐  │
│                  │    │  │ Prompt约束+脱敏过滤 │  │
│                  │    │  └────────────────────┘  │
└───────┬──────────┘    └────────┬─────────────────┘
        │                        │
┌───────▼────────────────────────▼────────────────┐
│              基础设施层                           │
│  PostgreSQL+pgvector │ Redis │ Milvus           │
└─────────────────────────────────────────────────┘
```

## 核心设计：Harness 思想

**传统方式**：开发者画固定流程图 → Agent 按图执行
**Harness 方式**：声明式注册工具 → LLM 自主决策流程

```
# 加新能力 = 注册一个 @tool 函数，零改流程代码
@tool
async def new_capability(param: str) -> str:
    """工具描述（LLM 靠这个决定何时调用）"""
    return "result"

registry.register(new_capability)  # 完成
```

### 三层安全防护

| 层 | 机制 | 作用 |
|---|------|------|
| 知识分级 | PUBLIC / INTERNAL / SECRET | 入库时标记，检索时过滤 |
| Prompt 约束 | System Prompt 规则 | 禁止输出内部术语、错误码、架构细节 |
| 输出脱敏 | 正则匹配 + 替换 | 兜底拦截泄露的内部关键词 |

## 快速开始

### 1. 启动基础设施

```bash
cd agent-forge-infra
docker-compose up -d    # PostgreSQL, Redis, Milvus, Kafka
```

### 2. 启动 Java 服务

```bash
cd agent-forge-java
mvn clean install -DskipTests

# 各服务分别启动
cd agent-forge-gateway   && mvn spring-boot:run   # :8080
cd agent-forge-tool-bank && mvn spring-boot:run   # :8082
cd agent-forge-knowledge && mvn spring-boot:run   # :8084
cd agent-forge-data      && mvn spring-boot:run   # :8085
```

### 3. 启动 Python Agent Harness

```bash
cd agent-forge-python
pip install -e .
cp .env.example .env    # 设置 OPENAI_API_KEY
python run.py           # :8090
```

### 4. 启动前端

```bash
cd agent-forge-ui
npm install && npm run dev    # :3000
```

## 项目结构

```
agent-forge/
├── agent-forge-java/          # ☕ Java 能力底座
│   ├── agent-forge-common/    #   公共模块
│   ├── agent-forge-gateway/   #   API 网关 (:8080)
│   ├── agent-forge-tool-bank/ #   银企 MCP 工具 (:8082)
│   ├── agent-forge-knowledge/ #   知识库服务 (:8084) ← FAQ + BM25 + 向量
│   └── agent-forge-data/      #   数据服务 (:8085)
│
├── agent-forge-python/        # 🐍 Python Agent Harness
│   ├── agent_core/harness/    #   Harness 引擎 (registry, engine, bootstrap)
│   │   ├── tools/             #     声明式工具 (bank_tools, knowledge_tools)
│   │   ├── engine.py          #     LLM ↔ Tool 执行循环
│   │   └── registry.py        #     工具注册表
│   ├── agent_core/safety/     #   安全层 (prompts, filter)
│   ├── agent_core/knowledge/  #   知识检索 (FAQ → BM25 → Vector)
│   └── api/routes.py          #   FastAPI 接口 (:8090)
│
├── agent-forge-ui/            # 🖥️ Vue 3 前端 (:3000)
│
└── agent-forge-infra/         # 🐳 Docker 基础设施
    ├── docker-compose.yml
    └── init-db.sql            #   含 FAQ 种子数据 + Wiki 文档示例
```

## API 接口

### Agent Harness (Python :8090)

| 接口 | 方法 | 说明 |
|------|------|------|
| `/api/agent/chat` | POST SSE | 流式对话（Harness 驱动） |
| `/api/agent/diagnose` | POST | 问题诊断 |
| `/api/agent/repair` | POST | 自动修复 |
| `/api/agent/tools` | GET | 查看已注册工具 |

### Knowledge Service (Java :8084)

| 接口 | 方法 | 说明 |
|------|------|------|
| `/api/knowledge/search?mode=faq` | GET | FAQ 精确匹配 |
| `/api/knowledge/search?mode=bm25` | GET | BM25 关键词检索 |
| `/api/knowledge/search?mode=vector` | GET | 向量语义检索 |
| `/api/knowledge/search?mode=hybrid` | GET | RRF 混合检索 |
| `/api/knowledge/faq` | POST | 创建 FAQ |
| `/api/knowledge/chunks/{id}/permission` | PUT | 修改知识片段权限等级 |
