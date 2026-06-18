"""FastAPI application entry point — Agent Harness powered."""

from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware
from api.routes import router
import logging

logging.basicConfig(
    level=logging.INFO,
    format="%(asctime)s [%(name)s] %(levelname)s: %(message)s",
)

app = FastAPI(
    title="AgentForge - Agent Harness",
    description="Multi-agent collaboration platform — Harness architecture with safety filtering",
    version="2.0.0",
)

app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)

app.include_router(router, prefix="/api/agent")


@app.get("/health")
async def health():
    return {
        "status": "UP",
        "service": "agent-forge-python",
        "architecture": "harness",
        "version": "2.0.0",
    }
