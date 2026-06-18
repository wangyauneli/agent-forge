"""Knowledge retrieval layer — multi-strategy search with permission filtering.

Search strategy (layered, falls back through layers):
1. FAQ exact match  — zero latency, no LLM, zero leak risk
2. BM25 keyword     — precise match for error codes, log keywords
3. Vector semantic  — fuzzy/semantic matching

Each result carries a permission level (PUBLIC / INTERNAL / SECRET).
Only PUBLIC + INTERNAL results are passed to the LLM.
SECRET results are logged for audit but never included in context.
"""

import logging
from dataclasses import dataclass
from enum import Enum
from typing import Any

import httpx

from config.settings import get_settings

logger = logging.getLogger(__name__)


class PermissionLevel(str, Enum):
    PUBLIC = "PUBLIC"       # Can cite directly to customer
    INTERNAL = "INTERNAL"   # Rewrite before output, never raw
    SECRET = "SECRET"       # Reasoning only, never output


@dataclass
class RetrievalResult:
    """A single retrieval result with permission metadata."""
    content: str
    source: str               # e.g. "wiki:银企直联运维手册" or "faq:Q001"
    score: float
    permission: PermissionLevel
    metadata: dict | None = None

    @property
    def safe_for_context(self) -> bool:
        return self.permission in (PermissionLevel.PUBLIC, PermissionLevel.INTERNAL)


class KnowledgeRetriever:
    """Unified knowledge retriever that calls Java knowledge service."""

    def __init__(self):
        settings = get_settings()
        self.base_url = settings.knowledge_service_url
        self._client: httpx.AsyncClient | None = None

    async def _get_client(self) -> httpx.AsyncClient:
        if self._client is None or self._client.is_closed:
            self._client = httpx.AsyncClient(timeout=15.0)
        return self._client

    # ── 1. FAQ Exact Match ──────────────────────────────────────
    async def search_faq(self, query: str, top_k: int = 3) -> list[RetrievalResult]:
        """Search FAQ table for exact/keyword matches."""
        client = await self._get_client()
        try:
            resp = await client.get(
                f"{self.base_url}/api/knowledge/faq/search",
                params={"query": query, "topK": top_k},
            )
            resp.raise_for_status()
            items = resp.json().get("data", [])
            return [
                RetrievalResult(
                    content=item["answer"],
                    source=f"faq:{item.get('id', '?')}",
                    score=item.get("score", 1.0),
                    permission=PermissionLevel.PUBLIC,  # FAQ is always public
                )
                for item in items
            ]
        except Exception as e:
            logger.debug(f"FAQ search unavailable: {e}")
            return []

    # ── 2. BM25 Keyword Search ──────────────────────────────────
    async def search_bm25(self, query: str, kb_id: int | None = None, top_k: int = 5) -> list[RetrievalResult]:
        """Full-text keyword search via PostgreSQL tsvector."""
        client = await self._get_client()
        params: dict[str, Any] = {"query": query, "topK": top_k, "mode": "bm25"}
        if kb_id:
            params["kbId"] = kb_id
        try:
            resp = await client.get(
                f"{self.base_url}/api/knowledge/search", params=params
            )
            resp.raise_for_status()
            return self._parse_results(resp.json().get("data", []))
        except Exception as e:
            logger.debug(f"BM25 search error: {e}")
            return []

    # ── 3. Vector Semantic Search ───────────────────────────────
    async def search_vector(self, query: str, kb_id: int | None = None, top_k: int = 5) -> list[RetrievalResult]:
        """Semantic vector search via pgvector."""
        client = await self._get_client()
        params: dict[str, Any] = {"query": query, "topK": top_k, "mode": "vector"}
        if kb_id:
            params["kbId"] = kb_id
        try:
            resp = await client.get(
                f"{self.base_url}/api/knowledge/search", params=params
            )
            resp.raise_for_status()
            return self._parse_results(resp.json().get("data", []))
        except Exception as e:
            logger.debug(f"Vector search error: {e}")
            return []

    # ── Hybrid Search (all layers combined) ─────────────────────
    async def hybrid_search(self, query: str, kb_id: int | None = None) -> list[RetrievalResult]:
        """Execute all search strategies, merge, deduplicate, and permission-filter."""
        faq_results = await self.search_faq(query, top_k=3)
        # If FAQ hit is high-confidence, short-circuit (zero-cost)
        if faq_results and faq_results[0].score >= 0.9:
            logger.info(f"FAQ short-circuit: {faq_results[0].source}")
            return faq_results

        bm25_results = await self.search_bm25(query, kb_id, top_k=5)
        vector_results = await self.search_vector(query, kb_id, top_k=5)

        # Merge: FAQ first, then BM25, then vector
        merged = self._deduplicate(faq_results + bm25_results + vector_results)

        # Filter: only pass PUBLIC + INTERNAL to the agent
        safe = [r for r in merged if r.safe_for_context]
        secret = [r for r in merged if not r.safe_for_context]

        if secret:
            logger.info(f"Filtered {len(secret)} SECRET results from knowledge context")

        return safe[:10]  # Cap context size

    # ── Build context string for LLM ────────────────────────────
    async def build_context(self, query: str, kb_id: int | None = None) -> str:
        """Retrieve knowledge and build a context string for LLM injection."""
        results = await self.hybrid_search(query, kb_id)
        if not results:
            return ""

        parts = []
        for r in results:
            level_tag = f"[{r.permission.value}]"
            parts.append(f"{level_tag} (来源: {r.source}, 相关度: {r.score:.2f})\n{r.content}")

        return "\n\n---\n\n".join(parts)

    # ── Internal helpers ────────────────────────────────────────
    @staticmethod
    def _parse_results(items: list[dict]) -> list[RetrievalResult]:
        return [
            RetrievalResult(
                content=item.get("content", item.get("snippet", "")),
                source=item.get("source", f"wiki:{item.get('fileName', '?')}"),
                score=item.get("score", 0.0),
                permission=PermissionLevel(item.get("permission", "INTERNAL")),
                metadata=item.get("metadata"),
            )
            for item in items
        ]

    @staticmethod
    def _deduplicate(results: list[RetrievalResult]) -> list[RetrievalResult]:
        """Remove near-duplicate results by content hash, keep highest score."""
        seen: dict[str, RetrievalResult] = {}
        for r in results:
            key = r.content[:100]  # Simple dedup by first 100 chars
            if key not in seen or r.score > seen[key].score:
                seen[key] = r
        return sorted(seen.values(), key=lambda r: r.score, reverse=True)

    async def close(self):
        if self._client and not self._client.is_closed:
            await self._client.aclose()


# Singleton
_retriever: KnowledgeRetriever | None = None

def get_knowledge_retriever() -> KnowledgeRetriever:
    global _retriever
    if _retriever is None:
        _retriever = KnowledgeRetriever()
    return _retriever
