from __future__ import annotations

from uuid import uuid4

from fastapi import APIRouter, Header, HTTPException
from pydantic import BaseModel, Field

from app.graph.build import get_graph

router = APIRouter()


class ChatRequest(BaseModel):
    message: str = Field(..., min_length=1)
    sessionId: str | None = None
    probeErp: bool = False


class ChatResponse(BaseModel):
    sessionId: str
    reply: str
    intent: str
    citations: list = Field(default_factory=list)
    pendingAction: dict | None = None
    traceId: str | None = None
    slots: dict = Field(default_factory=dict)
    confidence: float | None = None


@router.get("/healthz")
async def healthz():
    return {"status": "ok", "service": "juyuan-erp-agent", "graph": "intent"}


@router.post("/api/v1/chat", response_model=ChatResponse)
async def chat(
    body: ChatRequest,
    authorization: str | None = Header(default=None),
    tenant_id: str | None = Header(default=None, alias="tenant-id"),
):
    if not authorization:
        raise HTTPException(status_code=401, detail="未登录")

    session_id = body.sessionId or str(uuid4())
    result = await get_graph().ainvoke(
        {
            "messages": [{"role": "human", "content": body.message}],
            "user_token": authorization,
            "tenant_id": tenant_id or "",
            "session_id": session_id,
            "probe_erp": body.probeErp,
            "intent": None,
            "slots": {},
            "tool_results": [],
            "citations": [],
            "pending_action": None,
            "error": None,
        }
    )
    return ChatResponse(
        sessionId=session_id,
        reply=result.get("reply") or "",
        intent=result.get("intent") or "unknown",
        citations=result.get("citations") or [],
        pendingAction=result.get("pending_action"),
        traceId=None,
        slots=result.get("slots") or {},
        confidence=result.get("confidence"),
    )
