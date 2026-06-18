"""Chat node for LangGraph - handles LLM conversation."""
from langchain_openai import ChatOpenAI
from config.settings import get_settings

def create_llm(temperature: float = None):
    settings = get_settings()
    return ChatOpenAI(
        model=settings.openai_model,
        api_key=settings.openai_api_key,
        base_url=settings.openai_base_url,
        temperature=temperature or settings.default_temperature,
        streaming=True,
    )
