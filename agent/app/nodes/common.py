from __future__ import annotations

from app.graph.state import AgentState


def last_human_text(state: AgentState) -> str:
    messages = state.get("messages") or []
    for item in reversed(messages):
        role = (item.get("role") or item.get("type") or "").lower()
        if role in ("human", "user"):
            return str(item.get("content") or "")
    if messages:
        return str(messages[-1].get("content") or "")
    return ""
