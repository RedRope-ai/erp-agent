# 聚源进销存 · 智能助手（Agent-0）

独立 Python 服务：FastAPI + LangGraph。本阶段只做**回声**和**库存只读探针**，不接真实意图 / RAG / 写单据。

鉴权与 ERP 相同：浏览器登录态的 `Authorization`、`tenant-id` 原样透传到 `yudao-server`。不另发业务 token，不启用 `yudao-module-ai1-springai`。

## 启动

需要 Python 3.11+。ERP 后端默认 `http://localhost:48080`，管理端开发代理把 `/agent-api` 转到本服务 `8100`。

```bash
cd agent
python -m venv .venv
# Windows
.venv\Scripts\activate
# Linux / macOS
# source .venv/bin/activate

pip install -r requirements.txt
copy .env.example .env   # Linux: cp .env.example .env
uvicorn app.main:app --host 0.0.0.0 --port 8100
```

健康检查：

```bash
curl -s http://127.0.0.1:8100/healthz
```

应返回：

```json
{"status":"ok","service":"juyuan-erp-agent","graph":"echo"}
```

对话（把 TOKEN / TENANT 换成浏览器里的真实值）：

```bash
curl -s http://127.0.0.1:8100/api/v1/chat ^
  -H "Authorization: Bearer TOKEN" -H "tenant-id: TENANT" -H "Content-Type: application/json" ^
  -d "{\"message\":\"你好\",\"probeErp\":false}"
```

`probeErp: true` 时会请求 `GET /admin-api/erp/stock/page?pageNo=1&pageSize=1`，回复里带 `total`，或明确写出权限 / 连接失败原因。

## 管理端入口

1. 执行 `sql/mysql/erp-agent-menu.sql`（可重复执行），给角色勾选「智能助手」或使用超级管理员。
2. 启动前端（`yudao-ui-admin-vue3`，开发端口见 `.env.local`，常见 5173）。
3. **导航栏**：ERP → 智能助手，打开整页对话。
4. **浮球**：登录后右下角助手球；点击弹出可拖动对话框。浮球本身也可拖动。整页与浮球共用同一会话。

前端开发代理：`/agent-api` → `http://127.0.0.1:8100`（见 `vite.config.ts`）。

## 测试

```bash
cd agent
pytest -q
```

## 阶段边界

| 做 | 不做 |
|----|------|
| 健康检查、回声、库存分页探针 | 意图分类、RAG、记忆、评测 |
| 透传当前用户 token | 调用 create / update-status / close |
| 侧栏整页 + 可拖动浮球 | 启用 Java `yudao-module-ai1-springai` |

后续阶段见 `AGENTS.md`：Agent-1 意图 → Agent-2 只读工具 → … → Agent-5 补货草稿人工确认。
