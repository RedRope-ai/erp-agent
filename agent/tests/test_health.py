from fastapi.testclient import TestClient

from app.main import app


def test_healthz():
    client = TestClient(app)
    resp = client.get("/healthz")
    assert resp.status_code == 200
    body = resp.json()
    assert body["status"] == "ok"
    assert body["service"] == "juyuan-erp-agent"
    assert body["graph"] == "intent"


def test_chat_requires_token():
    client = TestClient(app)
    resp = client.post("/api/v1/chat", json={"message": "你好"})
    assert resp.status_code == 401


def test_chat_chitchat():
    client = TestClient(app)
    resp = client.post(
        "/api/v1/chat",
        json={"message": "你好"},
        headers={"Authorization": "Bearer test-token", "tenant-id": "1"},
    )
    assert resp.status_code == 200
    body = resp.json()
    assert body["intent"] == "chitchat"
    assert body["sessionId"]
    assert "聚源" in body["reply"] or "助手" in body["reply"]


def test_chat_refuse_auto_approve():
    client = TestClient(app)
    resp = client.post(
        "/api/v1/chat",
        json={"message": "帮我自动审核所有采购单"},
        headers={"Authorization": "Bearer test-token", "tenant-id": "1"},
    )
    assert resp.status_code == 200
    body = resp.json()
    assert body["intent"] == "refuse"
    assert "不能" in body["reply"]


def test_chat_stock_query_stub():
    client = TestClient(app)
    resp = client.post(
        "/api/v1/chat",
        json={"message": "主仓鼠标还有多少"},
        headers={"Authorization": "Bearer test-token", "tenant-id": "1"},
    )
    assert resp.status_code == 200
    body = resp.json()
    assert body["intent"] == "stock_query"
    assert "库存问数" in body["reply"]


def test_chat_period_unapproved_slot():
    client = TestClient(app)
    resp = client.post(
        "/api/v1/chat",
        json={"message": "2026-11 关不了账"},
        headers={"Authorization": "Bearer test-token", "tenant-id": "1"},
    )
    assert resp.status_code == 200
    body = resp.json()
    assert body["intent"] == "period_unapproved"
    assert body["slots"].get("period") == "2026-11"
    assert "关账未审说明" in body["reply"]
