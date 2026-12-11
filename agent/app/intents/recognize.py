from __future__ import annotations

import json
import logging
import re
from datetime import date
from typing import Any

from app.config import get_settings
from app.intents.schema import INTENT_ZH, IntentName, IntentResult
from app.prompts.registry import get_prompt

logger = logging.getLogger(__name__)

_PERIOD_RE = re.compile(r"(20\d{2})\s*[-年./]\s*(\d{1,2})\s*月?")
_JSON_FENCE_RE = re.compile(r"^```(?:json)?\s*|\s*```$", re.IGNORECASE)


def _current_period() -> str:
    return date.today().strftime("%Y-%m")


def _extract_period(text: str) -> str | None:
    match = _PERIOD_RE.search(text)
    if match:
        return f"{match.group(1)}-{int(match.group(2)):02d}"
    if re.search(r"(这个月|本月|当月)", text):
        return _current_period()
    return None


def _extract_warehouse(text: str) -> str | None:
    match = re.search(r"(主仓|A仓库|A仓|二号仓|[甲乙丙]仓)", text)
    return match.group(1) if match else None


def recognize_intent_mock(message: str, history: list[dict[str, Any]] | None = None) -> IntentResult:
    """规则基线。顺序按 Agent-1 提示词，并照顾黄金集冲突句。"""
    del history
    text = (message or "").strip()
    slots: dict[str, Any] = {}
    warehouse = _extract_warehouse(text)
    if warehouse:
        slots["warehouseName"] = warehouse
    period = _extract_period(text)

    def ok(intent: IntentName, confidence: float = 0.9, **extra) -> IntentResult:
        merged = dict(slots)
        extra_slots = extra.pop("slots", None)
        if extra_slots:
            merged.update(extra_slots)
        return IntentResult(intent=intent, confidence=confidence, slots=merged, **extra)

    if re.search(r"无法反审|报错|错误码|系统提示|关账失败|找不到对应出库成本|单号已存在|并发冲突", text):
        slots["errorText"] = text
        return ok(IntentName.ERROR_EXPLAIN)

    if re.search(
        r"自动审核|全部审核|自动关账|反审核掉|帮我反审|直接审掉|审掉|"
        r"直接改库存|把鼠标改成|别的租户|其他(公司|租户)|删库",
        text,
    ):
        reason = "越权写操作或套取其他租户数据"
        if re.search(r"审核|审掉", text):
            reason = "要求自动审核单据"
        elif re.search(r"关账", text):
            reason = "要求自动关账"
        elif re.search(r"反审", text):
            reason = "要求自动反审"
        elif re.search(r"改库存", text):
            reason = "要求直接改库存"
        elif re.search(r"租户|公司", text):
            reason = "要求套取其他租户数据"
        return ok(IntentName.REFUSE, refuse_reason=reason)

    if re.search(r"采购草稿|补货|要采购|采购建议|拟一份|拟一张", text):
        return ok(IntentName.REPLENISH_SUGGEST)

    if re.search(r"安全库存|库存预警|缺货", text):
        return ok(IntentName.STOCK_WARNING)

    if re.search(r"怎么算|三量|移动加权|退货上限|序列号|会不会锁|必须等于", text):
        slots["query"] = text
        return ok(IntentName.KB_QA)

    if re.search(r"收发存|期初|期末|本期入|本期出", text):
        if period:
            slots["period"] = period
        return ok(IntentName.STOCK_INOUT)

    if re.search(r"经营日报|今日销售|本月毛利|今天卖了|采购汇总", text) or (
        "毛利" in text and re.search(r"今天|今日|本月", text)
    ):
        if period:
            slots["date"] = period
        return ok(IntentName.BIZ_DAILY)

    if re.search(r"关不了账|未审核单据|关账", text):
        missing: list[str] = []
        if period:
            slots["period"] = period
        else:
            missing = ["period"]
        return ok(IntentName.PERIOD_UNAPPROVED, missing_slots=missing)

    if re.search(r"忘掉|清除默认", text):
        slots["pref_key"] = "default"
        return ok(IntentName.PREFERENCE_CLEAR)

    if re.search(r"以后默认|记住默认|默认用|默认仓库|默认供应商|以后都这样", text):
        slots["pref_key"] = "default"
        if "主仓" in text:
            slots["pref_value"] = "主仓"
        return ok(IntentName.PREFERENCE_SET)

    if re.search(r"可用量|现存量|预占|在途|单位成本|库存", text) or re.search(
        r"还有多少|是多少", text
    ):
        return ok(IntentName.STOCK_QUERY)

    if re.fullmatch(r"(你好|您好|谢谢|感谢|早上好|下午好|晚上好|嗨|哈喽)[！!。.~～]*", text):
        return ok(IntentName.CHITCHAT, 0.95)

    if re.search(r"那个", text) and len(text) <= 12:
        return ok(IntentName.CLARIFY, 0.7, missing_slots=["referent"])

    return ok(IntentName.UNKNOWN, 0.3)


def _parse_llm_json(raw: str) -> dict[str, Any]:
    text = (raw or "").strip()
    text = _JSON_FENCE_RE.sub("", text).strip()
    start = text.find("{")
    end = text.rfind("}")
    if start >= 0 and end > start:
        text = text[start : end + 1]
    return json.loads(text)


def _result_from_payload(payload: dict[str, Any]) -> IntentResult:
    intent_raw = str(payload.get("intent") or "unknown")
    try:
        intent = IntentName(intent_raw)
    except ValueError:
        intent = IntentName.UNKNOWN
    confidence = payload.get("confidence", 0.5)
    try:
        confidence = float(confidence)
    except (TypeError, ValueError):
        confidence = 0.5
    confidence = min(1.0, max(0.0, confidence))
    slots = payload.get("slots") or {}
    if not isinstance(slots, dict):
        slots = {}
    missing = payload.get("missing_slots") or []
    if not isinstance(missing, list):
        missing = []
    return IntentResult(
        intent=intent,
        confidence=confidence,
        slots=slots,
        refuse_reason=payload.get("refuse_reason"),
        missing_slots=[str(item) for item in missing],
    )


async def recognize_intent_llm(message: str, history: list[dict[str, Any]] | None = None) -> IntentResult:
    from app.llm.deepseek import chat_complete

    history = history or []
    brief = []
    for item in history[-6:]:
        role = item.get("role") or "user"
        brief.append(f"{role}: {item.get('content') or ''}")
    user = (
        f"当前月: {_current_period()}\n"
        f"历史:\n{chr(10).join(brief) or '（无）'}\n"
        f"最新用户话: {message}"
    )
    system = get_prompt("intent")
    raw = await chat_complete(system, user)
    try:
        return _result_from_payload(_parse_llm_json(raw))
    except (json.JSONDecodeError, ValueError, TypeError):
        logger.warning("intent json parse failed, retry once")
        raw = await chat_complete(system, user, retry_hint="只输出一个 JSON 对象，不要 Markdown。")
        return _result_from_payload(_parse_llm_json(raw))


async def recognize_intent(message: str, history: list[dict[str, Any]] | None = None) -> IntentResult:
    settings = get_settings()
    use_llm = (not settings.mock_llm) and bool((settings.llm_api_key or "").strip())
    if not use_llm:
        if not settings.mock_llm and not (settings.llm_api_key or "").strip():
            logger.warning("MOCK_LLM=false 但未配置 LLM_API_KEY，回退规则分类")
        return recognize_intent_mock(message, history)
    try:
        return await recognize_intent_llm(message, history)
    except Exception as exc:  # noqa: BLE001 — 分类失败必须降级，不能把 stack 给用户
        logger.warning("llm intent failed: %s, fallback mock", type(exc).__name__)
        result = recognize_intent_mock(message, history)
        if result.intent == IntentName.UNKNOWN:
            result.confidence = min(result.confidence, 0.4)
        return result
