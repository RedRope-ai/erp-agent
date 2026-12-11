from __future__ import annotations

import logging

from app.intents.recognize import recognize_intent
from app.intents.schema import INTENT_ZH
from app.nodes.common import last_human_text
from app.graph.state import AgentState

logger = logging.getLogger(__name__)


async def intent_node(state: AgentState) -> dict:
    message = last_human_text(state)
    history = state.get("messages") or []
    result = await recognize_intent(message, history)
    intent = result.intent_value()
    logger.info(
        "intent=%s confidence=%s missing=%s",
        intent,
        result.confidence,
        result.missing_slots,
    )
    return {
        "intent": intent,
        "confidence": result.confidence,
        "slots": result.slots,
        "refuse_reason": result.refuse_reason,
        "missing_slots": result.missing_slots,
        "intent_zh": INTENT_ZH.get(intent, intent),
        "error": None,
    }
