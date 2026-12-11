from __future__ import annotations

from app.graph.state import AgentState


async def chitchat_node(state: AgentState) -> dict:
    del state
    reply = (
        "你好，我是聚源进销存助手。可以问库存可用量、安全库存预警、"
        "关账未审、收发存、经营日报或业务规则。需要改单据时，请在系统里由有权限的同事操作。"
    )
    return {"reply": reply}
