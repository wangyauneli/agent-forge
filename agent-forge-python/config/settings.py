from pydantic_settings import BaseSettings
from functools import lru_cache


class Settings(BaseSettings):
    # ── LLM ────────────────────────────────────────────────────
    openai_api_key: str = "sk-placeholder"
    openai_base_url: str = "https://api.openai.com/v1"
    openai_model: str = "gpt-4o-mini"

    # ── Redis ──────────────────────────────────────────────────
    redis_host: str = "localhost"
    redis_port: int = 6379
    redis_db: int = 0

    # ── Java MCP Server (tool services) ────────────────────────
    mcp_bank_tool_url: str = "http://localhost:8082"
    mcp_base_tool_url: str = "http://localhost:8083"

    # ── Java Knowledge Service ─────────────────────────────────
    knowledge_service_url: str = "http://localhost:8084"

    # ── Java Data Service ──────────────────────────────────────
    data_service_url: str = "http://localhost:8085"

    # ── Agent Harness ──────────────────────────────────────────
    max_turns: int = 15
    max_tool_calls_per_turn: int = 5
    default_temperature: float = 0.7

    # ── Safety ─────────────────────────────────────────────────
    enable_output_filter: bool = True

    model_config = {"env_file": ".env", "env_file_encoding": "utf-8"}


@lru_cache
def get_settings() -> Settings:
    return Settings()
