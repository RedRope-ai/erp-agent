from __future__ import annotations

from app.graph.state import AgentState
from app.intents.schema import INTENT_ZH
from app.prompts.registry import render_prompt

_SLOT_ASK = {
    "period": "请补充会计月，格式如 2026-11。",
    "referent": "请说明是哪张单据或哪个产品，我这边看不到上文指代。",
    "productName": "请补充产品名称。",
    "warehouseName": "请补充仓库名称。",
}


async def clarify_node(state: AgentState) -> dict:
    missing = state.get("missing_slots") or []
    intent = state.get("intent") or "clarify"
    intent_zh = state.get("intent_zh") or INTENT_ZH.get(intent, intent)
    ask = _SLOT_ASK.get(missing[0], "请再补充一下关键信息。") if missing else "请再补充一下关键信息。"
    render_prompt("clarify", missing_slots=",".join(missing) or "（未列出）", intent_zh=intent_zh)
    if intent == "period_unapproved" or "period" in missing:
        reply = f"已识别为「{intent_zh}」，但还缺少会计期间。{ask}"
    else:
        reply = f"{ask}"
    return {"reply": reply, "pending_action": None}
