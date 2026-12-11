from __future__ import annotations

from typing import Any, TypedDict


class AgentState(TypedDict, total=False):
    messages: list[dict[str, Any]]
    user_token: str
    tenant_id: str
    session_id: str
    intent: str | None
    slots: dict[str, Any]
    tool_results: list[Any]
    citations: list[Any]
    pending_action: dict[str, Any] | None
    error: str | None
    probe_erp: bool
    reply: str
    confidence: float
    refuse_reason: str | None
    missing_slots: list[str]
    intent_zh: str
