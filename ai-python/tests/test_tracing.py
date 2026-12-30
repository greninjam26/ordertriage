import pytest

from app.settings import Settings
from app.tracing import create_tracer


@pytest.mark.parametrize(
    "public_key, secret_key, expected",
    [
        ("public", "secret", True),
        ("public", "", False),
        ("", "", False),
    ],
)
def test_records_only_with_both_keys(monkeypatch, public_key, secret_key, expected):
    options = {}
    # Replaces Langfuse, so the tests never send anything.
    monkeypatch.setattr("app.tracing.Langfuse", lambda **given: options.update(given))

    create_tracer(
        Settings(
            jwt_public_key="test",
            llm_api_key="test",
            langfuse_public_key=public_key,
            langfuse_secret_key=secret_key,
        )
    )

    assert options["tracing_enabled"] is expected
