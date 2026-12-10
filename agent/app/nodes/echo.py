from __future__ import annotations

import httpx

from app.config import get_settings
from app.erp_client import ErpApiError, ErpClient
from app.graph.state import AgentState


def _last_human_text(state: AgentState) -> str:
    messages = state.get("messages") or []
    for item in reversed(messages):
        role = (item.get("role") or item.get("type") or "").lower()
        if role in ("human", "user"):
            return str(item.get("content") or "")
    if messages:
        return str(messages[-1].get("content") or "")
    return ""


async def echo_node(state: AgentState) -> dict:
    message = _last_human_text(state)
    if not state.get("probe_erp"):
        return {
            "intent": "echo",
            "reply": f"（聚源进销存助手占位）你说：{message}",
            "error": None,
            "slots": {},
            "tool_results": [],
            "citations": [],
            "pending_action": None,
        }

    settings = get_settings()
    client = ErpClient(
        base_url=settings.erp_base_url,
        token=state.get("user_token") or "",
        tenant_id=state.get("tenant_id") or "",
    )
    try:
        data = await client.get(
            "/admin-api/erp/stock/page",
            params={"pageNo": 1, "pageSize": 1},
        )
        total = (data or {}).get("total")
        return {
            "intent": "echo",
            "reply": f"（聚源进销存助手占位）库存分页 total={total}",
            "error": None,
            "slots": {},
            "tool_results": [{"tool": "stock.page", "total": total}],
            "citations": [],
            "pending_action": None,
        }
    except ErpApiError as exc:
        if exc.http_status in (401, 403) or exc.code in (401, 403):
            reply = "登录失效或无库存查询权限"
        else:
            reply = f"ERP 调用失败：{exc.msg}"
        return {
            "intent": "echo",
            "reply": reply,
            "error": exc.msg,
            "slots": {},
            "tool_results": [],
            "citations": [],
            "pending_action": None,
        }
    except (httpx.ConnectError, httpx.TimeoutException, OSError):
        return {
            "intent": "echo",
            "reply": "无法连接进销存服务，请检查 agent 配置 erp_base_url",
            "error": "erp_unreachable",
            "slots": {},
            "tool_results": [],
            "citations": [],
            "pending_action": None,
        }
