import base64
from datetime import UTC, datetime, timedelta

import jwt
import pytest
from cryptography.hazmat.primitives.asymmetric import rsa
from cryptography.hazmat.primitives.serialization import Encoding, PublicFormat
from fastapi.testclient import TestClient

from app.main import app
from app.settings import Settings, get_settings

# New keys for each test run, so tests never need the real ones.
PRIVATE_KEY = rsa.generate_private_key(public_exponent=65537, key_size=2048)
OTHER_KEY = rsa.generate_private_key(public_exponent=65537, key_size=2048)

client = TestClient(app)


@pytest.fixture(autouse=True)
def use_test_key():
    public_key = PRIVATE_KEY.public_key().public_bytes(
        Encoding.DER, PublicFormat.SubjectPublicKeyInfo
    )
    settings = Settings(
        jwt_public_key=base64.b64encode(public_key).decode(), llm_api_key="test"
    )
    app.dependency_overrides[get_settings] = lambda: settings
    yield
    app.dependency_overrides.clear()


def create_token(key=PRIVATE_KEY, issuer="ordertriage", minutes=30):
    now = datetime.now(UTC)
    claims = {
        "iss": issuer,
        "sub": "7",
        "tenant_id": 1,
        "roles": ["OPERATOR"],
        "iat": now,
        "exp": now + timedelta(minutes=minutes),
    }
    return jwt.encode(claims, key, algorithm="RS256")


def get_me(token):
    return client.get("/ai/me", headers={"Authorization": f"Bearer {token}"})


def test_accepts_a_valid_token():
    response = get_me(create_token())

    assert response.status_code == 200
    assert response.json() == {"user_id": 7, "tenant_id": 1, "roles": ["OPERATOR"]}


def test_rejects_an_expired_token():
    assert get_me(create_token(minutes=-5)).status_code == 401


def test_rejects_a_missing_token():
    assert client.get("/ai/me").status_code == 401


def test_rejects_a_token_signed_with_another_key():
    assert get_me(create_token(key=OTHER_KEY)).status_code == 401


def test_rejects_another_issuer():
    assert get_me(create_token(issuer="pokemon")).status_code == 401
