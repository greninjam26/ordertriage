import pytest
from fastapi.testclient import TestClient

from app.auth import CurrentUser, get_current_user
from app.chat import NO_SOURCE_ANSWER, ModelAnswer
from app.database import get_connection
from app.gateway import ModelError, get_gateway
from app.main import app
from app.sops import SopSection

client = TestClient(app)

LOW_STOCK = SopSection(id=11, title="Low stock", content="Wait 14 days.")
LATE_ORDERS = SopSection(id=12, title="Late orders", content="Cancel after 2 days.")


class FakeGateway:
    def __init__(self):
        self.error = None
        self.reply = ModelAnswer(
            answer="Wait for stock.", has_enough_information=True, source_ids=[11]
        )
        self.message = None

    def ask(self, instructions, question, answer_type):
        if self.error:
            raise self.error
        self.message = question
        return self.reply


@pytest.fixture
def gateway(monkeypatch):
    fake = FakeGateway()
    user = CurrentUser(user_id=7, tenant_id=1, roles=["OPERATOR"])

    def fake_search(connection, gateway, tenant_id, question):
        assert tenant_id == user.tenant_id
        return [LOW_STOCK, LATE_ORDERS]

    monkeypatch.setattr("app.chat.search_sops", fake_search)
    app.dependency_overrides[get_gateway] = lambda: fake
    app.dependency_overrides[get_current_user] = lambda: user
    app.dependency_overrides[get_connection] = lambda: None
    yield fake
    app.dependency_overrides.clear()


def ask(question):
    return client.post("/ai/chat", json={"question": question})


def test_answers_with_its_sources(gateway):
    response = ask("Why is it late?")

    assert response.status_code == 200
    assert response.json() == {
        "answer": "Wait for stock.",
        "has_enough_information": True,
        "sources": [{"id": 11, "title": "Low stock", "content": "Wait 14 days."}],
    }


def test_gives_the_model_the_question_and_sops(gateway):
    ask("Why is it late?")

    assert "Why is it late?" in gateway.message
    assert "[11] Low stock: Wait 14 days." in gateway.message
    assert "[12] Late orders: Cancel after 2 days." in gateway.message


def test_returns_503_when_the_model_fails(gateway):
    gateway.error = ModelError()

    assert ask("Why is it late?").status_code == 503


def test_rejects_an_empty_question(gateway):
    response = ask("")

    assert response.status_code == 422


def test_rejects_a_missing_token():
    assert ask("Why is it late?").status_code == 401


def test_ignores_made_up_sources(gateway):
    gateway.reply.source_ids = [11, 99]

    sources = ask("Why is it late?").json()["sources"]

    assert [source["id"] for source in sources] == [11]


def test_does_not_trust_an_answer_without_a_real_source(gateway):
    gateway.reply.source_ids = [99]

    assert ask("Why is it late?").json() == {
        "answer": NO_SOURCE_ANSWER,
        "has_enough_information": False,
        "sources": [],
    }


def test_shows_no_sources_without_enough_information(gateway):
    gateway.reply.has_enough_information = False

    assert ask("Why is it late?").json()["sources"] == []
