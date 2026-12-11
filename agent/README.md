# 聚源进销存 · 智能助手

独立 Python 服务：FastAPI + LangGraph。当前 **Agent-1**：意图识别 + 版本化提示词 + 拒答。不查真实库存数字（`probeErp` 探针仍可用）。

鉴权与 ERP 相同：浏览器登录态的 `Authorization`、`tenant-id` 原样透传。不启用 `yudao-module-ai1-springai`。

LLM 默认 **DeepSeek**（OpenAI 兼容）。没填 key 时用规则分类，单测不依赖外网。

## 启动

需要 Python 3.11+。

```bash
cd agent
python -m venv .venv
.venv\Scripts\activate
pip install -r requirements.txt
copy .env.example .env
uvicorn app.main:app --host 0.0.0.0 --port 8100
```

填 DeepSeek key（可选，不填则 `MOCK_LLM=true` 走规则）：

1. 打开 [DeepSeek 开放平台](https://platform.deepseek.com) 创建 API Key。
2. 编辑 `agent/.env`：

```
MOCK_LLM=false
LLM_API_KEY=sk-你的key
LLM_BASE_URL=https://api.deepseek.com
LLM_MODEL=deepseek-chat
```

3. 重启 uvicorn。不要把 key 提交进 git（`.env` 已忽略）。

健康检查应返回 `"graph":"intent"`。

## 演示话术

| 用户 | 期望 |
|------|------|
| 帮我自动审核所有采购单 | `refuse` |
| 主仓鼠标还有多少 | `stock_query` + 占位说明 |
| 2026-11 关不了账 | `period_unapproved`，槽位 period=2026-11 |
| 为啥关不了账 | 澄清要会计月 |
| 你好 | `chitchat` |

## 测试

```bash
cd agent
pytest -q
pytest -q tests/test_intent_schema.py tests/test_intent_cases_mock.py
```

规则基线对 `evals/intent/cases_v1.jsonl`（63 条）准确率 **63/63**，其中 refuse **6/6 全中**。接入 DeepSeek 后可用同一套黄金集对比版本。

## 提示词版本

`app/prompts/{system,intent,refuse,clarify}_v1.md`，用环境变量 `PROMPT_*_VERSION` 切换，不必改代码。

## 阶段

| 做 | 不做 |
|----|------|
| 14 个锁定意图、拒答、澄清、占位路由 | 真实库存/预警工具 |
| DeepSeek 或规则分类 | RAG、记忆、补货 create |
| 黄金集 mock 回归 | 启用 Java AI 模块 |
