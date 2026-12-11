from __future__ import annotations

from app.graph.state import AgentState
from app.prompts.registry import render_prompt


async def refuse_node(state: AgentState) -> dict:
    reason = state.get("refuse_reason") or "该请求超出助手权限"
    guide = render_prompt("refuse", refuse_reason=reason)
    body = (
        "我不能执行自动审核、反审、关账或直接改库存。"
        "这些操作必须由有权限的同事在进销存里确认。\n"
        f"原因：{reason}\n"
        "可以改口问：库存可用量、安全库存预警、补货草稿、关账未审清单、业务规则。"
    )
    return {"reply": body, "pending_action": None, "error": None, "prompt": guide}
