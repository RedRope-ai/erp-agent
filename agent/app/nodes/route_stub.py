from __future__ import annotations

import json

from app.graph.state import AgentState
from app.intents.schema import INTENT_ZH


async def route_stub_node(state: AgentState) -> dict:
    intent = state.get("intent") or "unknown"
    intent_zh = state.get("intent_zh") or INTENT_ZH.get(intent, intent)
    slots = state.get("slots") or {}
    slots_json = json.dumps(slots, ensure_ascii=False)
    reply = (
        f"已识别意图：{intent_zh}。数据查询与草稿能力将在数据中台接通后提供。"
        f"当前槽位：{slots_json}"
    )
    return {"reply": reply, "pending_action": None}
