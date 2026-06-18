"""Bootstrap — wires up the Harness with all tools, memory, knowledge, and safety.

Usage:
    from agent_core.harness.bootstrap import get_harness
    harness = get_harness()
    response = await harness.run("付款单 PAY123 超时了", conversation_id="xxx")
"""

import logging

from agent_core.harness.engine import AgentConfig, HarnessEngine
from agent_core.harness.registry import ToolRegistry
from agent_core.harness.tools.bank_tools import register_bank_tools
from agent_core.harness.tools.knowledge_tools import register_knowledge_tools
from agent_core.knowledge.retriever import KnowledgeRetriever, get_knowledge_retriever
from agent_core.memory.memory import ConversationMemory
from agent_core.safety.filter import SafetyFilter, get_safety_filter

logger = logging.getLogger(__name__)

# ── Singletons ──────────────────────────────────────────────────
_registry: ToolRegistry | None = None
_memory: ConversationMemory | None = None
_engine: HarnessEngine | None = None


def _build_registry() -> ToolRegistry:
    """Build and populate the tool registry."""
    registry = ToolRegistry()
    register_bank_tools(registry)
    register_knowledge_tools(registry)
    logger.info(f"Tool registry ready: {registry.get_tool_names()}")
    return registry


def get_harness(config: AgentConfig | None = None) -> HarnessEngine:
    """Get or create the singleton Harness engine."""
    global _registry, _memory, _engine

    if _engine is None:
        _registry = _build_registry()
        _memory = ConversationMemory()
        _engine = HarnessEngine(
            registry=_registry,
            memory=_memory,
            knowledge_retriever=get_knowledge_retriever(),
            safety_filter=get_safety_filter(),
            config=config or AgentConfig(),
        )
        logger.info("Harness engine initialized")

    return _engine


def get_registry() -> ToolRegistry:
    """Get the tool registry (for inspection/debugging)."""
    global _registry
    if _registry is None:
        _registry = _build_registry()
    return _registry
