from typing import Annotated

from fastapi import APIRouter, Depends, HTTPException
from pydantic import BaseModel, Field

from app.auth import get_current_user
from app.gateway import ModelError, ModelGateway, get_gateway

INSTRUCTIONS = """
You help staff at an online store find out why orders are delayed.
You can't see any orders, stock or company procedures yet.
If a question needs them, say so and set has_enough_information to false.
Never make up facts.
"""

router = APIRouter(prefix="/ai", dependencies=[Depends(get_current_user)])


class ChatRequest(BaseModel):
    question: str = Field(min_length=1, max_length=1000)


class ChatAnswer(BaseModel):
    answer: str
    has_enough_information: bool


@router.post("/chat")
def chat(
    request: ChatRequest,
    gateway: Annotated[ModelGateway, Depends(get_gateway)],
) -> ChatAnswer:
    try:
        return gateway.ask(INSTRUCTIONS, request.question, ChatAnswer)
    except ModelError as error:
        raise HTTPException(
            status_code=503, detail="The AI is unavailable right now. Please try again."
        ) from error
