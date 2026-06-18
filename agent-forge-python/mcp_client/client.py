"""MCP (Model Context Protocol) client for calling Java tool services."""
import httpx
import logging
from typing import Any

logger = logging.getLogger(__name__)

class McpClient:
    def __init__(self, base_url: str, timeout: float = 30.0):
        self.base_url = base_url.rstrip("/")
        self.timeout = timeout
    
    async def call_tool(self, tool_path: str, params: dict[str, Any] = None) -> dict:
        """Call a Java tool service via HTTP (REST-style MCP)."""
        url = f"{self.base_url}{tool_path}"
        async with httpx.AsyncClient(timeout=self.timeout) as client:
            if params:
                resp = await client.post(url, json=params)
            else:
                resp = await client.get(url)
            resp.raise_for_status()
            return resp.json()
    
    async def get_tool_definitions(self) -> list[dict]:
        """Discover available tools from MCP Server."""
        url = f"{self.base_url}/mcp/tools"
        async with httpx.AsyncClient(timeout=self.timeout) as client:
            resp = await client.get(url)
            resp.raise_for_status()
            return resp.json()
