from __future__ import annotations

import logging

from openai import AsyncOpenAI

from app.config import get_settings

logger = logging.getLogger(__name__)


def deepseek_configured() -> bool:
    settings = get_settings()
    return bool((settings.llm_api_key or "").strip())


def build_client() -> AsyncOpenAI:
    settings = get_settings()
    base = (settings.llm_base_url or "https://api.deepseek.com").rstrip("/")
    return AsyncOpenAI(
        api_key=settings.llm_api_key,
        base_url=base,
        timeout=settings.llm_timeout_seconds,
    )


async def chat_complete(system: str, user: str, retry_hint: str | None = None) -> str:
    """调用 DeepSeek Chat Completions（OpenAI 兼容）。不记录 api_key。"""
    settings = get_settings()
    client = build_client()
    messages = [
        {"role": "system", "content": system},
        {"role": "user", "content": user if not retry_hint else f"{user}\n\n{retry_hint}"},
    ]
    resp = await client.chat.completions.create(
        model=settings.llm_model or "deepseek-chat",
        messages=messages,
        temperature=0,
    )
    choice = resp.choices[0].message.content if resp.choices else ""
    logger.info("llm.complete model=%s chars=%s", settings.llm_model, len(choice or ""))
    return choice or ""
