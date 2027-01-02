from typing import Annotated

from fastapi import APIRouter, Depends, HTTPException
from psycopg import Connection
from pydantic import BaseModel, Field

from app.auth import CurrentUser, get_current_user
from app.database import get_connection
from app.gateway import ModelError, ModelGateway, get_gateway
from app.sops import SopSection, search_sops

INSTRUCTIONS = """
You help staff at an online store deal with delayed orders.
Answer only from the company procedures you are given. Never make up facts.
You can't see any orders or stock yet.

- Put the number of every procedure section you used in source_ids.
- If the procedures don't cover the question, say so, set has_enough_information
  to false and leave source_ids empty. Don't suggest a procedure for a different problem.
- If a question needs order or stock data, do the same.
- If two procedures conflict, say what each one tells staff to do, use both as
  sources and don't choose one.
- In the answer, call procedures by their titles, never by their numbers.
"""

NO_SOURCE_ANSWER = "I couldn't find a company procedure that answers this."

router = APIRouter(prefix="/ai", dependencies=[Depends(get_current_user)])


class ChatRequest(BaseModel):
    question: str = Field(min_length=1, max_length=1000)


# What the model returns.
class ModelAnswer(BaseModel):
    answer: str
    has_enough_information: bool
    source_ids: list[int]


# What the user gets.
class ChatAnswer(BaseModel):
    answer: str
    has_enough_information: bool
    sources: list[SopSection]


def build_message(question: str, sections: list[SopSection]) -> str:
    procedures = "\n\n".join(
        f"[{section.id}] {section.title}: {section.content}" for section in sections
    )
    return f"Company procedures:\n\n{procedures}\n\nQuestion: {question}"


def check_answer(answer: ModelAnswer, sections: list[SopSection]) -> ChatAnswer:
    if not answer.has_enough_information:
        return ChatAnswer(
            answer=answer.answer, has_enough_information=False, sources=[]
        )

    # Ignores any source the model made up.
    sources = [section for section in sections if section.id in answer.source_ids]

    if len(sources) == 0:
        return ChatAnswer(
            answer=NO_SOURCE_ANSWER, has_enough_information=False, sources=[]
        )

    return ChatAnswer(
        answer=answer.answer, has_enough_information=True, sources=sources
    )


@router.post("/chat")
def chat(
    request: ChatRequest,
    user: Annotated[CurrentUser, Depends(get_current_user)],
    gateway: Annotated[ModelGateway, Depends(get_gateway)],
    connection: Annotated[Connection, Depends(get_connection)],
) -> ChatAnswer:
    try:
        # The store comes from the login token, so users can't ask for another store's SOPs.
        sections = search_sops(connection, gateway, user.tenant_id, request.question)
        answer = gateway.ask(
            INSTRUCTIONS, build_message(request.question, sections), ModelAnswer
        )
    except ModelError as error:
        raise HTTPException(
            status_code=503, detail="The AI is unavailable right now. Please try again."
        ) from error
    return check_answer(answer, sections)
