from fastapi.testclient import TestClient

from app.main import app


def test_healthz():
    client = TestClient(app)
    resp = client.get("/healthz")
    assert resp.status_code == 200
    body = resp.json()
    assert body["status"] == "ok"
    assert body["service"] == "juyuan-erp-agent"
    assert body["graph"] == "echo"


def test_chat_requires_token():
    client = TestClient(app)
    resp = client.post("/api/v1/chat", json={"message": "你好"})
    assert resp.status_code == 401


def test_chat_echo():
    client = TestClient(app)
    resp = client.post(
        "/api/v1/chat",
        json={"message": "你好"},
        headers={"Authorization": "Bearer test-token", "tenant-id": "1"},
    )
    assert resp.status_code == 200
    body = resp.json()
    assert body["intent"] == "echo"
    assert "你好" in body["reply"]
    assert body["sessionId"]
