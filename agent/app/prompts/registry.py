from __future__ import annotations

from pathlib import Path

from app.config import get_settings

PROMPTS_DIR = Path(__file__).resolve().parent


def get_prompt(name: str, version: str | None = None) -> str:
    """加载 `app/prompts/{name}_{version}.md`。version 缺省时读配置。"""
    settings = get_settings()
    resolved = version or {
        "system": settings.prompt_system_version,
        "intent": settings.prompt_intent_version,
        "refuse": settings.prompt_refuse_version,
        "clarify": settings.prompt_clarify_version,
    }.get(name, "v1")
    path = PROMPTS_DIR / f"{name}_{resolved}.md"
    if not path.is_file():
        raise FileNotFoundError(f"提示词不存在: {path.name}")
    return path.read_text(encoding="utf-8")


def render_prompt(name: str, version: str | None = None, **kwargs: str) -> str:
    text = get_prompt(name, version)
    for key, value in kwargs.items():
        text = text.replace("{{" + key + "}}", value)
    return text
