import json

import httpx2
import pytest
from pydantic import BaseModel

from app.gateway import ModelError, ModelGateway
from app.settings import Settings


class Answer(BaseModel):
    text: str


def model_reply(content):
    return httpx2.Response(
        200,
        json={
            "id": "1",
            "object": "chat.completion",
            "created": 0,
            "model": "test",
            "choices": [
                {
                    "index": 0,
                    "finish_reason": "stop",
                    "message": {"role": "assistant", "content": content},
                }
            ],
        },
    )


# Plays the part of the model, so tests are free and work without the internet.
def fake_gateway(*replies):
    remaining = list(replies)
    requests = []

    def handle(request):
        requests.append(request)
        reply = remaining.pop(0)
        if isinstance(reply, Exception):
            raise reply
        return reply

    gateway = ModelGateway(Settings(jwt_public_key="test", llm_api_key="test"))
    fake_model = httpx2.Client(transport=httpx2.MockTransport(handle))
    gateway.client = gateway.client.with_options(http_client=fake_model)
    return gateway, requests


def test_returns_a_checked_answer():
    gateway, requests = fake_gateway(model_reply('{"text": "Hi"}'))

    assert gateway.ask("Be helpful", "Hello?", Answer) == Answer(text="Hi")
    assert len(requests) == 1


def test_tries_again_when_the_model_is_busy():
    gateway, requests = fake_gateway(
        httpx2.Response(503), model_reply('{"text": "Hi"}')
    )

    assert gateway.ask("Be helpful", "Hello?", Answer) == Answer(text="Hi")
    assert len(requests) == 2


def test_gives_up_after_three_timeouts():
    timeout = httpx2.ReadTimeout("too slow")
    gateway, requests = fake_gateway(timeout, timeout, timeout)

    with pytest.raises(ModelError):
        gateway.ask("Be helpful", "Hello?", Answer)
    assert len(requests) == 3


def test_rejects_an_answer_in_the_wrong_format():
    gateway, _ = fake_gateway(model_reply('{"wrong": "Hi"}'))

    with pytest.raises(ModelError):
        gateway.ask("Be helpful", "Hello?", Answer)


def test_does_not_retry_a_wrong_key():
    gateway, requests = fake_gateway(httpx2.Response(401))

    with pytest.raises(ModelError):
        gateway.ask("Be helpful", "Hello?", Answer)
    assert len(requests) == 1


def test_embeds_texts():
    reply = httpx2.Response(
        200,
        json={
            "object": "list",
            "model": "test",
            "data": [
                {"object": "embedding", "index": 0, "embedding": [0.1, 0.2]},
                {"object": "embedding", "index": 1, "embedding": [0.3, 0.4]},
            ],
            "usage": {"prompt_tokens": 1, "total_tokens": 1},
        },
    )
    gateway, requests = fake_gateway(reply)

    assert gateway.embed(["One", "Two"]) == [[0.1, 0.2], [0.3, 0.4]]
    assert len(requests) == 1
    assert json.loads(requests[0].content)["dimensions"] == 768


def test_reports_a_failed_embedding():
    gateway, requests = fake_gateway(httpx2.Response(401))

    with pytest.raises(ModelError):
        gateway.embed(["One", "Two"])

    assert len(requests) == 1
