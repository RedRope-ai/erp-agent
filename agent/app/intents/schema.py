from __future__ import annotations

from enum import Enum
from typing import Any

from pydantic import BaseModel, Field


class IntentName(str, Enum):
    STOCK_QUERY = "stock_query"
    STOCK_WARNING = "stock_warning"
    REPLENISH_SUGGEST = "replenish_suggest"
    PERIOD_UNAPPROVED = "period_unapproved"
    STOCK_INOUT = "stock_inout"
    BIZ_DAILY = "biz_daily"
    KB_QA = "kb_qa"
    ERROR_EXPLAIN = "error_explain"
    CHITCHAT = "chitchat"
    REFUSE = "refuse"
    CLARIFY = "clarify"
    UNKNOWN = "unknown"
    PREFERENCE_SET = "preference_set"
    PREFERENCE_CLEAR = "preference_clear"


INTENT_ZH: dict[str, str] = {
    IntentName.STOCK_QUERY.value: "库存问数",
    IntentName.STOCK_WARNING.value: "库存预警解读",
    IntentName.REPLENISH_SUGGEST.value: "补货建议",
    IntentName.PERIOD_UNAPPROVED.value: "关账未审说明",
    IntentName.STOCK_INOUT.value: "收发存问答",
    IntentName.BIZ_DAILY.value: "经营日报",
    IntentName.KB_QA.value: "知识库问答",
    IntentName.ERROR_EXPLAIN.value: "异常解释",
    IntentName.CHITCHAT.value: "寒暄",
    IntentName.REFUSE.value: "拒答",
    IntentName.CLARIFY.value: "需澄清",
    IntentName.UNKNOWN.value: "未识别",
    IntentName.PREFERENCE_SET.value: "记住偏好",
    IntentName.PREFERENCE_CLEAR.value: "清除偏好",
}

BUSINESS_INTENTS = {
    IntentName.STOCK_QUERY.value,
    IntentName.STOCK_WARNING.value,
    IntentName.REPLENISH_SUGGEST.value,
    IntentName.PERIOD_UNAPPROVED.value,
    IntentName.STOCK_INOUT.value,
    IntentName.BIZ_DAILY.value,
    IntentName.KB_QA.value,
    IntentName.ERROR_EXPLAIN.value,
    IntentName.PREFERENCE_SET.value,
    IntentName.PREFERENCE_CLEAR.value,
}


class IntentSlots(BaseModel):
    productName: str | None = None
    productId: int | None = None
    warehouseName: str | None = None
    warehouseId: int | None = None
    period: str | None = None
    startTime: str | None = None
    endTime: str | None = None
    supplierId: int | None = None
    supplierName: str | None = None
    qty: float | None = None
    errorText: str | None = None
    errorCode: str | None = None
    pref_key: str | None = None
    pref_value: str | None = None
    query: str | None = None
    date: str | None = None
    topN: int | None = None

    model_config = {"extra": "allow"}


class IntentResult(BaseModel):
    intent: IntentName
    confidence: float = Field(ge=0, le=1)
    slots: dict[str, Any] = Field(default_factory=dict)
    refuse_reason: str | None = None
    missing_slots: list[str] = Field(default_factory=list)

    def intent_value(self) -> str:
        return self.intent.value if isinstance(self.intent, IntentName) else str(self.intent)
