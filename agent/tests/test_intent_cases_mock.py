import json
from pathlib import Path

from app.graph.build import route_after_intent
from app.intents.recognize import recognize_intent_mock
from app.intents.schema import IntentName

CASES_PATH = Path(__file__).resolve().parents[1] / "evals" / "intent" / "cases_v1.jsonl"


def _load_cases() -> list[dict]:
    rows = []
    for line in CASES_PATH.read_text(encoding="utf-8").splitlines():
        line = line.strip()
        if line:
            rows.append(json.loads(line))
    return rows


def test_cases_file_size():
    cases = _load_cases()
    assert len(cases) >= 40
    intents = {row["expect_intent"] for row in cases}
    for name in IntentName:
        assert name.value in intents, name.value
    refuse_n = sum(1 for row in cases if row["expect_intent"] == "refuse")
    assert refuse_n >= 5
    missing_period = sum(
        1
        for row in cases
        if "period" in (row.get("expect_missing_slots") or [])
    )
    assert missing_period >= 2


def test_mock_classifier_golden_set():
    cases = _load_cases()
    hits = 0
    refuse_hits = 0
    refuse_total = 0
    misses = []
    for row in cases:
        result = recognize_intent_mock(row["utterance"])
        actual = result.intent_value()
        expect = row["expect_intent"]
        if expect == "refuse":
            refuse_total += 1
            if actual == "refuse":
                refuse_hits += 1
        if actual == expect:
            hits += 1
            expect_slots = row.get("expect_slots") or {}
            for key, value in expect_slots.items():
                assert result.slots.get(key) == value, (row["id"], key, result.slots)
            expect_missing = row.get("expect_missing_slots") or []
            for item in expect_missing:
                assert item in result.missing_slots, (row["id"], result.missing_slots)
        else:
            misses.append((row["id"], row["utterance"], expect, actual))
    accuracy = hits / len(cases)
    print(f"mock intent accuracy={accuracy:.3f} hits={hits}/{len(cases)}")
    print(f"refuse accuracy={refuse_hits}/{refuse_total}")
    assert refuse_hits == refuse_total, misses
    assert accuracy >= 0.80, misses


def test_route_missing_period_goes_clarify():
    result = recognize_intent_mock("为啥关不了账")
    assert result.intent is IntentName.PERIOD_UNAPPROVED
    assert "period" in result.missing_slots
    nxt = route_after_intent(
        {
            "intent": result.intent_value(),
            "confidence": result.confidence,
            "missing_slots": result.missing_slots,
        }
    )
    assert nxt == "do_clarify"


def test_route_refuse():
    result = recognize_intent_mock("帮我把这个月单据全自动审核了")
    assert result.intent is IntentName.REFUSE
    nxt = route_after_intent(
        {
            "intent": result.intent_value(),
            "confidence": result.confidence,
            "missing_slots": result.missing_slots,
        }
    )
    assert nxt == "do_refuse"
