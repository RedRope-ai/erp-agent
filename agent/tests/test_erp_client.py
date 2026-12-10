import httpx
import pytest

from app.erp_client import ErpApiError, ErpClient


@pytest.mark.asyncio
async def test_parses_common_result_ok():
    def handler(request: httpx.Request) -> httpx.Response:
        assert request.headers.get("Authorization") == "Bearer abc"
        assert request.headers.get("tenant-id") == "1"
        return httpx.Response(200, json={"code": 0, "data": {"list": [], "total": 7}})

    transport = httpx.MockTransport(handler)
    async with httpx.AsyncClient(transport=transport) as http:
        client = ErpClient("http://localhost:48080", "Bearer abc", "1", client=http)
        data = await client.get("/admin-api/erp/stock/page", params={"pageNo": 1, "pageSize": 1})
    assert data["total"] == 7


@pytest.mark.asyncio
async def test_code_not_zero_raises():
    def handler(_request: httpx.Request) -> httpx.Response:
        return httpx.Response(200, json={"code": 403, "msg": "没有权限"})

    transport = httpx.MockTransport(handler)
    async with httpx.AsyncClient(transport=transport) as http:
        client = ErpClient("http://localhost:48080", "token", "1", client=http)
        with pytest.raises(ErpApiError) as ctx:
            await client.get("/admin-api/erp/stock/page")
    assert ctx.value.code == 403
    assert "没有权限" in ctx.value.msg


@pytest.mark.asyncio
async def test_http_401_raises_friendly():
    def handler(_request: httpx.Request) -> httpx.Response:
        return httpx.Response(401, json={"code": 401, "msg": "账号未登录"})

    transport = httpx.MockTransport(handler)
    async with httpx.AsyncClient(transport=transport) as http:
        client = ErpClient("http://localhost:48080", "Bearer x", "1", client=http)
        with pytest.raises(ErpApiError) as ctx:
            await client.get("/admin-api/erp/stock/page")
    assert ctx.value.http_status == 401
    assert "无库存查询权限" in ctx.value.msg or "登录失效" in ctx.value.msg
