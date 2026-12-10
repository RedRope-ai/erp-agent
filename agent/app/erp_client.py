from __future__ import annotations

from typing import Any

import httpx


class ErpApiError(Exception):
    """ERP CommonResult 失败或 HTTP 鉴权失败。"""

    def __init__(self, code: int, msg: str, http_status: int | None = None):
        self.code = code
        self.msg = msg
        self.http_status = http_status
        super().__init__(msg)


class ErpClient:
    """透传当前用户 Authorization / tenant-id 调 ERP。禁止使用超级 token。"""

    def __init__(
        self,
        base_url: str,
        token: str,
        tenant_id: str | None,
        client: httpx.AsyncClient | None = None,
        timeout: float = 15.0,
    ):
        self.base_url = (base_url or "").rstrip("/")
        self.token = token or ""
        self.tenant_id = tenant_id or ""
        self._client = client
        self._timeout = timeout

    def _headers(self) -> dict[str, str]:
        auth = self.token.strip()
        if auth and not auth.lower().startswith("bearer "):
            auth = "Bearer " + auth
        headers = {"Authorization": auth}
        if self.tenant_id:
            headers["tenant-id"] = str(self.tenant_id)
        return headers

    def _parse(self, resp: httpx.Response) -> Any:
        if resp.status_code in (401, 403):
            raise ErpApiError(resp.status_code, "登录失效或无库存查询权限", resp.status_code)
        try:
            body = resp.json()
        except ValueError as exc:
            raise ErpApiError(resp.status_code, "ERP 响应不是 JSON", resp.status_code) from exc
        if resp.status_code >= 400:
            msg = body.get("msg") or body.get("detail") or f"HTTP {resp.status_code}"
            raise ErpApiError(resp.status_code, str(msg), resp.status_code)
        code = body.get("code", -1)
        if code != 0:
            raise ErpApiError(int(code), str(body.get("msg") or "ERP 业务失败"), resp.status_code)
        return body.get("data")

    async def get(self, path: str, params: dict | None = None) -> Any:
        url = self.base_url + (path if path.startswith("/") else "/" + path)
        if self._client is not None:
            resp = await self._client.get(url, headers=self._headers(), params=params)
            return self._parse(resp)
        async with httpx.AsyncClient(timeout=self._timeout) as client:
            resp = await client.get(url, headers=self._headers(), params=params)
            return self._parse(resp)

    async def post(self, path: str, json: dict | None = None) -> Any:
        url = self.base_url + (path if path.startswith("/") else "/" + path)
        if self._client is not None:
            resp = await self._client.post(url, headers=self._headers(), json=json)
            return self._parse(resp)
        async with httpx.AsyncClient(timeout=self._timeout) as client:
            resp = await client.post(url, headers=self._headers(), json=json)
            return self._parse(resp)

    async def put(self, path: str, json: dict | None = None) -> Any:
        url = self.base_url + (path if path.startswith("/") else "/" + path)
        if self._client is not None:
            resp = await self._client.put(url, headers=self._headers(), json=json)
            return self._parse(resp)
        async with httpx.AsyncClient(timeout=self._timeout) as client:
            resp = await client.put(url, headers=self._headers(), json=json)
            return self._parse(resp)
