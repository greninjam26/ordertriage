from langfuse import Langfuse

from app.settings import Settings


def create_tracer(settings: Settings) -> Langfuse:
    secret_key = settings.langfuse_secret_key.get_secret_value()

    return Langfuse(
        public_key=settings.langfuse_public_key,
        secret_key=secret_key,
        base_url=settings.langfuse_base_url,
        tracing_enabled=bool(settings.langfuse_public_key and secret_key),
    )
