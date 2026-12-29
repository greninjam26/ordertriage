import pytest
from fastapi.testclient import TestClient

from app.auth import CurrentUser, get_current_user
from app.chat import ChatAnswer
from app.gateway import ModelError, get_gateway
from app.main import app

client = TestClient(app)


class FakeGateway:
    def __init__(self):
        self.error = None

    def ask(self, instructions, question, answer_type):
        if self.error:
            raise self.error
        return ChatAnswer(answer=f"You asked: {question}", has_enough_information=False)


@pytest.fixture
def gateway():
    fake = FakeGateway()
    user = CurrentUser(user_id=7, tenant_id=1, roles=["OPERATOR"])
    app.dependency_overrides[get_gateway] = lambda: fake
    app.dependency_overrides[get_current_user] = lambda: user
    yield fake
    app.dependency_overrides.clear()


def ask(question):
    return client.post("/ai/chat", json={"question": question})


def test_answers_a_question(gateway):
    response = ask("Why is it late?")

    assert response.status_code == 200
    assert response.json() == {
        "answer": "You asked: Why is it late?",
        "has_enough_information": False,
    }


def test_returns_503_when_the_model_fails(gateway):
    gateway.error = ModelError()

    assert ask("Why is it late?").status_code == 503


def test_rejects_an_empty_question(gateway):
    response = ask("")

    assert response.status_code == 422


def test_rejects_a_missing_token():
    assert ask("Why is it late?").status_code == 401
