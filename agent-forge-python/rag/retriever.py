"""RAG retrieval module - connects to Java knowledge service for vector search."""
import httpx
from config.settings import get_settings

class RagRetriever:
    def __init__(self):
        settings = get_settings()
        self.base_url = settings.knowledge_service_url
    
    async def search(self, query: str, knowledge_base_id: int = None, top_k: int = 5) -> list[dict]:
        async with httpx.AsyncClient(timeout=15.0) as client:
            params = {"query": query, "topK": top_k}
            if knowledge_base_id:
                params["knowledgeBaseId"] = knowledge_base_id
            resp = await client.get(f"{self.base_url}/api/knowledge/search", params=params)
            resp.raise_for_status()
            return resp.json().get("data", [])
    
    async def build_context(self, query: str, knowledge_base_id: int = None) -> str:
        results = await self.search(query, knowledge_base_id)
        if not results:
            return ""
        context_parts = [r.get("content", "") for r in results]
        return "\n\n---\n\n".join(context_parts)
