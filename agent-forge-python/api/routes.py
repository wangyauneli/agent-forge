"""API routes — powered by the Agent Harness.

Key change from old version:
- No more LangGraph workflow.get_agent()
- Uses HarnessEngine.run() — the LLM decides the flow, not a pre-built graph
- Knowledge retrieval + safety filtering are built into the engine
"""

import json
import logging
import uuid

from fastapi import APIRouter
from pydantic import BaseModel
from sse_starlette.sse import EventSourceResponse

from agent_core.harness.bootstrap import get_harness, get_registry
from agent_core.harness.engine import AgentConfig
from agent_core.memory.memory import ConversationMemory

logger = logging.getLogger(__name__)
router = APIRouter()
memory = ConversationMemory()


# ── Request Models ──────────────────────────────────────────────

class ChatRequest(BaseModel):
    message: str
    conversation_id: str | None = None
    knowledge_base_id: int | None = None


class DiagnoseRequest(BaseModel):
    issue: str
    conversation_id: str | None = None


class RepairRequest(BaseModel):
    issue: str
    conversation_id: str | None = None


# ── Chat (SSE Streaming) ────────────────────────────────────────

@router.post("/chat")
async def chat(request: ChatRequest):
    """SSE streaming chat endpoint — powered by Harness."""
    conversation_id = request.conversation_id or str(uuid.uuid4())

    config = AgentConfig(knowledge_base_id=request.knowledge_base_id)
    harness = get_harness(config)

    async def event_generator():
        full_response = ""
        try:
            full_response = await harness.run(
                user_message=request.message,
                conversation_id=conversation_id,
            )

            # Stream the response in chunks for SSE
            chunk_size = 20
            for i in range(0, len(full_response), chunk_size):
                chunk = full_response[i : i + chunk_size]
                yield {
                    "event": "message",
                    "data": json.dumps({"content": chunk, "done": False}, ensure_ascii=False),
                }

            yield {
                "event": "message",
                "data": json.dumps(
                    {"content": "", "done": True, "conversation_id": conversation_id},
                    ensure_ascii=False,
                ),
            }

        except Exception as e:
            logger.error(f"Agent error: {e}", exc_info=True)
            yield {"event": "error", "data": json.dumps({"error": str(e)})}

    return EventSourceResponse(event_generator())


# ── Diagnose ────────────────────────────────────────────────────

@router.post("/diagnose")
async def diagnose(request: DiagnoseRequest):
    """Diagnose a banking issue using the Harness."""
    conversation_id = request.conversation_id or str(uuid.uuid4())
    harness = get_harness()

    prompt = f"请诊断以下问题并给出详细报告：{request.issue}"
    response = await harness.run(
        user_message=prompt,
        conversation_id=conversation_id,
    )

    return {
        "code": 200,
        "data": {
            "conversation_id": conversation_id,
            "diagnosis": response,
        },
    }


# ── Repair ──────────────────────────────────────────────────────

@router.post("/repair")
async def repair(request: RepairRequest):
    """Attempt to repair a banking issue using the Harness."""
    conversation_id = request.conversation_id or str(uuid.uuid4())
    harness = get_harness()

    prompt = f"请尝试修复以下问题并报告结果：{request.issue}"
    response = await harness.run(
        user_message=prompt,
        conversation_id=conversation_id,
    )

    return {
        "code": 200,
        "data": {
            "conversation_id": conversation_id,
            "repair_result": response,
        },
    }


# ── Tools Inspection ────────────────────────────────────────────

@router.get("/tools")
async def list_tools():
    """List all registered tools in the Harness (for debugging/admin)."""
    registry = get_registry()
    return {
        "code": 200,
        "data": registry.describe(),
    }


# ── Conversation Management ─────────────────────────────────────

@router.get("/conversations")
async def list_conversations():
    """List all active conversations."""
    return {"code": 200, "data": []}


@router.get("/conversations/{conversation_id}/history")
async def get_history(conversation_id: str):
    """Get conversation history."""
    messages = await memory.get_messages(conversation_id)
    return {"code": 200, "data": messages}
