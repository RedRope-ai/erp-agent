from __future__ import annotations

from app.graph.state import AgentState


async def unknown_node(state: AgentState) -> dict:
    busy = state.get("error") == "classify_busy"
    prefix = "分类服务繁忙，先按未识别处理。" if busy else "这句我还不能对应到进销存事项。"
    reply = (
        f"{prefix}目前可以帮你：库存问数、预警解读、补货草稿建议、"
        "关账未审说明、收发存、经营日报、规则与报错解释。"
    )
    return {"reply": reply}
