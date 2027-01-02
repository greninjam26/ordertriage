from pathlib import Path
from typing import Literal

from pydantic import BaseModel, TypeAdapter

from app.chat import ChatAnswer

QUESTIONS_FILE = Path(__file__).with_name("questions.json")


class EvalQuestion(BaseModel):
    store: Literal["card-store", "sneaker-shop"]
    question: str
    # Titles of the SOPs to cite. Empty means no SOP covers the question.
    sources: list[str]


class Score(BaseModel):
    enough_information_correct: bool
    sources_correct: bool


def load_questions() -> list[EvalQuestion]:
    return TypeAdapter(list[EvalQuestion]).validate_json(QUESTIONS_FILE.read_text())


def score_answer(question: EvalQuestion, answer: ChatAnswer) -> Score:
    should_have_enough = question.sources != []

    # A set, because several sections can come from the same SOP.
    cited = {source.title for source in answer.sources}

    return Score(
        enough_information_correct=answer.has_enough_information == should_have_enough,
        sources_correct=cited == set(question.sources),
    )
