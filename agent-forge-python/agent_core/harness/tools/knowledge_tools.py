"""Knowledge tools — give the agent the ability to search the knowledge base on demand.

The agent can proactively search for information rather than relying only on
pre-retrieved context. This is useful when:
- The initial retrieval didn't find relevant information
- The agent needs to look up specific terms (error codes, bank names, etc.)
- The conversation shifts to a new topic
"""

from langchain_core.tools import tool
from agent_core.knowledge.retriever import get_knowledge_retriever, PermissionLevel


@tool
async def search_wiki(query: str, topic: str = "") -> str:
    """搜索银企直联知识库。当需要查找运维文档、操作指南、故障处理方法时使用。
    输入参数:
    - query: 搜索关键词或问题描述，如"付款超时处理方法"
    - topic: 可选的主题限定，如"银企直联"、"付款"、"对账"
    注意: 返回的知识已做安全脱敏处理，请基于返回内容回答。"""
    retriever = get_knowledge_retriever()
    results = await retriever.hybrid_search(query)

    if not results:
        return "未找到相关知识。建议尝试更具体的关键词，或联系技术支持。"

    parts = []
    for r in results[:5]:
        level_tag = f"[{r.permission.value}]"
        parts.append(f"{level_tag} {r.source} (相关度:{r.score:.2f}):\n{r.content}")

    return "\n\n---\n\n".join(parts)


@tool
async def search_faq(question: str) -> str:
    """搜索常见问题解答(FAQ)。当客户询问高频常见问题时优先使用此工具，速度更快。
    输入参数:
    - question: 客户的问题，尽量使用完整的问题表述"""
    retriever = get_knowledge_retriever()
    results = await retriever.search_faq(question, top_k=3)

    if not results:
        return "FAQ中未找到匹配的答案。"

    parts = []
    for r in results:
        parts.append(f"Q: {r.source}\nA: {r.content}")

    return "\n\n---\n\n".join(parts)


KNOWLEDGE_TOOLS = [search_wiki, search_faq]


def register_knowledge_tools(registry) -> None:
    """Register all knowledge tools into the Harness registry."""
    registry.register_many(KNOWLEDGE_TOOLS)
