from functools import lru_cache

from pydantic_settings import BaseSettings, SettingsConfigDict


class Settings(BaseSettings):
    model_config = SettingsConfigDict(
        env_file=".env",
        env_file_encoding="utf-8",
        extra="ignore",
    )

    erp_base_url: str = "http://localhost:48080"
    agent_host: str = "0.0.0.0"
    agent_port: int = 8100
    llm_api_key: str = ""
    llm_base_url: str = "https://api.deepseek.com"
    llm_model: str = "deepseek-chat"
    mock_llm: bool = True
    llm_timeout_seconds: float = 20
    prompt_system_version: str = "v1"
    prompt_intent_version: str = "v1"
    prompt_refuse_version: str = "v1"
    prompt_clarify_version: str = "v1"
    cors_origins: str = (
        "http://localhost:5173,http://127.0.0.1:5173,"
        "http://localhost:80,http://127.0.0.1:80"
    )


@lru_cache
def get_settings() -> Settings:
    return Settings()
