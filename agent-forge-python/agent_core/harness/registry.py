"""Tool Registry — declarative tool registration for the Agent Harness.

Usage:
    registry = ToolRegistry()
    registry.register(my_tool_function)
    tools = registry.get_tools()  # Returns list of LangChain @tool objects
"""

import logging
from langchain_core.tools import BaseTool

logger = logging.getLogger(__name__)


class ToolRegistry:
    """Manages tool registration and discovery for the agent."""

    def __init__(self):
        self._tools: dict[str, BaseTool] = {}

    def register(self, tool: BaseTool) -> None:
        """Register a single tool."""
        name = tool.name
        if name in self._tools:
            logger.warning(f"Tool '{name}' already registered, overwriting")
        self._tools[name] = tool
        logger.info(f"Registered tool: {name}")

    def register_many(self, tools: list[BaseTool]) -> None:
        """Register multiple tools at once."""
        for tool in tools:
            self.register(tool)

    def unregister(self, name: str) -> None:
        """Remove a tool by name."""
        self._tools.pop(name, None)

    def get_tools(self) -> list[BaseTool]:
        """Return all registered tools as a list (for LLM binding)."""
        return list(self._tools.values())

    def get_tool_names(self) -> list[str]:
        """Return all registered tool names."""
        return list(self._tools.keys())

    def has_tool(self, name: str) -> bool:
        return name in self._tools

    def describe(self) -> list[dict]:
        """Return a human-readable description of all registered tools."""
        return [
            {"name": t.name, "description": t.description}
            for t in self._tools.values()
        ]
