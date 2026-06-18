"""Agent Harness Engine — the core execution loop.

Unlike LangGraph's explicit graph, this engine uses a simple LLM loop:
  1. Build context (memory + knowledge + system prompt)
  2. Call LLM with tools
  3. If LLM requests tool calls → execute them → loop
  4. If LLM produces a final answer → safety filter → return

Adding new capabilities = registering a new @tool function.
No workflow code changes needed.
"""

import json
import logging
import uuid
from dataclasses import dataclass, field

from langchain_core.messages import (
    AIMessage,
    BaseMessage,
    HumanMessage,
    SystemMessage,
    ToolMessage,
)
from langchain_openai import ChatOpenAI

from agent_core.harness.registry import ToolRegistry
from agent_core.knowledge.retriever import KnowledgeRetriever, get_knowledge_retriever
from agent_core.memory.memory import ConversationMemory
from agent_core.nodes.chat_node import create_llm
from agent_core.safety.filter import SafetyFilter, get_safety_filter
from agent_core.safety.prompts import get_safe_system_message

logger = logging.getLogger(__name__)


@dataclass
class AgentConfig:
    """Configuration for an agent instance."""
    max_turns: int = 15
    max_tool_calls_per_turn: int = 5
    temperature: float = 0.7
    knowledge_base_id: int | None = None


class HarnessEngine:
    """
    The Agent Harness — a simple, extensible execution engine.

    Responsibilities:
    - Orchestrate the LLM ↔ Tool ↔ Knowledge loop
    - Enforce safety constraints (prompt + post-filter)
    - Manage conversation memory

    Does NOT:
    - Define workflow graphs (the LLM decides the flow)
    - Hard-code tool sequences (tools are registered declaratively)
    """

    def __init__(
        self,
        registry: ToolRegistry,
        memory: ConversationMemory,
        knowledge_retriever: KnowledgeRetriever | None = None,
        safety_filter: SafetyFilter | None = None,
        config: AgentConfig | None = None,
    ):
        self.registry = registry
        self.memory = memory
        self.knowledge = knowledge_retriever or get_knowledge_retriever()
        self.safety = safety_filter or get_safety_filter()
        self.config = config or AgentConfig()

    def _create_llm(self) -> ChatOpenAI:
        """Create an LLM instance bound with registered tools."""
        llm = create_llm(temperature=self.config.temperature)
        tools = self.registry.get_tools()
        if tools:
            llm = llm.bind_tools(tools)
        return llm

    async def run(
        self,
        user_message: str,
        conversation_id: str | None = None,
        stream_callback=None,
    ) -> str:
        """
        Execute one agent turn — the Harness loop.

        Args:
            user_message: The user's input
            conversation_id: For memory continuity
            stream_callback: Optional async callback for streaming chunks

        Returns:
            The safety-filtered response string
        """
        conversation_id = conversation_id or str(uuid.uuid4())
        llm = self._create_llm()

        # ── 1. Build knowledge context ──────────────────────────
        knowledge_context = ""
        try:
            knowledge_context = await self.knowledge.build_context(
                user_message, self.config.knowledge_base_id
            )
            if knowledge_context:
                logger.info(f"Knowledge context retrieved ({len(knowledge_context)} chars)")
        except Exception as e:
            logger.warning(f"Knowledge retrieval failed, continuing without: {e}")

        # ── 2. Build message history ────────────────────────────
        system_msg = get_safe_system_message(knowledge_context)
        history = await self.memory.get_messages(conversation_id)

        messages: list[BaseMessage] = [system_msg]
        for m in history:
            if m["role"] == "user":
                messages.append(HumanMessage(content=m["content"]))
            elif m["role"] == "assistant":
                messages.append(AIMessage(content=m["content"]))
        messages.append(HumanMessage(content=user_message))

        # ── 3. Harness Loop: LLM ↔ Tools ───────────────────────
        for turn in range(self.config.max_turns):
            logger.info(f"Harness turn {turn + 1}/{self.config.max_turns}")

            response = await llm.ainvoke(messages)

            if response.tool_calls:
                # Agent wants to use tools — execute them
                logger.info(f"Tool calls requested: {[tc['name'] for tc in response.tool_calls]}")
                messages.append(response)

                for tool_call in response.tool_calls[:self.config.max_tool_calls_per_turn]:
                    result = await self._execute_tool(tool_call)
                    messages.append(ToolMessage(
                        content=json.dumps(result, ensure_ascii=False),
                        tool_call_id=tool_call["id"],
                    ))

                # Continue the loop — LLM will process tool results
                continue
            else:
                # Agent produced a final answer — apply safety filter
                raw_output = response.content or ""
                safe_output = self.safety.filter(raw_output)

                # Save to memory
                await self.memory.add_message(conversation_id, "user", user_message)
                await self.memory.add_message(conversation_id, "assistant", safe_output)

                logger.info(f"Harness completed in {turn + 1} turns")
                return safe_output

        # Max turns reached
        fallback = "抱歉，我处理这个问题花费了较长时间。请尝试简化您的问题，或联系技术支持获取帮助。"
        await self.memory.add_message(conversation_id, "user", user_message)
        await self.memory.add_message(conversation_id, "assistant", fallback)
        return fallback

    async def _execute_tool(self, tool_call: dict) -> dict:
        """Execute a single tool call and return the result."""
        name = tool_call["name"]
        args = tool_call.get("args", {})

        if not self.registry.has_tool(name):
            logger.warning(f"Unknown tool requested: {name}")
            return {"error": f"Tool '{name}' is not available"}

        tool = self.registry._tools[name]
        try:
            result = await tool.ainvoke(args)
            logger.info(f"Tool '{name}' executed successfully")
            return {"result": result}
        except Exception as e:
            logger.error(f"Tool '{name}' failed: {e}", exc_info=True)
            return {"error": f"Tool execution failed: {str(e)}"}
