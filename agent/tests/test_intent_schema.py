import json

from app.intents.schema import INTENT_ZH, IntentName, IntentResult
from app.prompts.registry import get_prompt


def test_intent_enum_locked():
    expected = {
        "stock_query",
        "stock_warning",
        "replenish_suggest",
        "period_unapproved",
        "stock_inout",
        "biz_daily",
        "kb_qa",
        "error_explain",
        "chitchat",
        "refuse",
        "clarify",
        "unknown",
        "preference_set",
        "preference_clear",
    }
    assert {item.value for item in IntentName} == expected
    assert set(INTENT_ZH) == expected


def test_intent_result_parses_json():
    raw = {
        "intent": "stock_query",
        "confidence": 0.86,
        "slots": {"productName": "惠普", "warehouseName": "主仓"},
        "refuse_reason": None,
        "missing_slots": [],
    }
    result = IntentResult.model_validate(raw)
    assert result.intent is IntentName.STOCK_QUERY
    assert result.slots["productName"] == "惠普"


def test_unknown_intent_rejected_by_enum():
    try:
        IntentResult.model_validate(
            {"intent": "auto_approve", "confidence": 1, "slots": {}, "missing_slots": []}
        )
        assert False, "should reject"
    except Exception:
        pass


def test_prompt_registry_loads_v1():
    system = get_prompt("system", "v1")
    intent = get_prompt("intent", "v1")
    refuse = get_prompt("refuse", "v1")
    clarify = get_prompt("clarify", "v1")
    assert "version: system_v1" in system
    assert "version: intent_v1" in intent
    assert "stock_query" in intent
    assert "version: refuse_v1" in refuse
    assert "{{refuse_reason}}" in refuse
    assert "version: clarify_v1" in clarify
    json.dumps({"ok": True})
