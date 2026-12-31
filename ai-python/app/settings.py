from functools import lru_cache

from pydantic import SecretStr
from pydantic_settings import BaseSettings, SettingsConfigDict


class Settings(BaseSettings):
    model_config = SettingsConfigDict(env_file=".env")

    jwt_public_key: str

    # SecretStr shows ***** if the settings are ever printed or logged.
    llm_api_key: SecretStr
    llm_base_url: str = "https://generativelanguage.googleapis.com/v1beta/openai/"
    llm_model: str = "gemini-3.5-flash-lite"
    llm_timeout_seconds: float = 20
    embedding_model: str = "gemini-embedding-2"

    db_host: str = "localhost"
    db_port: int = 5432
    db_name: str = "ordertriage"
    ai_db_password: SecretStr = SecretStr("")

    # Optional: without these keys, nothing is sent to Langfuse.
    langfuse_public_key: str = ""
    langfuse_secret_key: SecretStr = SecretStr("")
    langfuse_base_url: str = "https://us.cloud.langfuse.com"


# Reads .env once instead of on every request.
@lru_cache
def get_settings() -> Settings:
    return Settings()
