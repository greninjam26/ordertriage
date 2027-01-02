from pathlib import Path

from app.chat import ChatAnswer
from app.sops import SopSection, split_sop
from evals.scoring import EvalQuestion, load_questions, score_answer

SOPS = Path(__file__).parent.parent / "sample-sops"

LOW_STOCK = SopSection(id=11, title="Low stock", content="Wait 14 days.")
LOW_STOCK_LIMITS = SopSection(id=12, title="Low stock", content="Don't cancel early.")
LATE_ORDERS = SopSection(id=13, title="Late orders", content="Cancel after 2 days.")


def question(sources):
    return EvalQuestion(store="card-store", question="Why?", sources=sources)


def answer(sources):
    return ChatAnswer(
        answer="Wait.", has_enough_information=len(sources) > 0, sources=sources
    )


def sop_titles(folder):
    return {split_sop(file.read_text()).title for file in (SOPS / folder).glob("*.md")}


def test_has_20_different_questions():
    questions = load_questions()

    assert len({(q.store, q.question) for q in questions}) == 20


# Catches typos, which would make a right answer look wrong.
def test_expects_only_sops_the_store_can_use():
    for q in load_questions():
        assert set(q.sources) <= sop_titles(q.store) | sop_titles("shared")


def test_accepts_the_right_sop():
    score = score_answer(question(["Low stock"]), answer([LOW_STOCK, LOW_STOCK_LIMITS]))

    assert score.enough_information_correct
    assert score.sources_correct


def test_rejects_a_missing_sop():
    score = score_answer(question(["Low stock", "Late orders"]), answer([LOW_STOCK]))

    assert score.enough_information_correct
    assert not score.sources_correct


def test_rejects_an_extra_sop():
    score = score_answer(question(["Low stock"]), answer([LOW_STOCK, LATE_ORDERS]))

    assert score.enough_information_correct
    assert not score.sources_correct


def test_rejects_an_answer_no_sop_covers():
    score = score_answer(question([]), answer([LOW_STOCK]))

    assert not score.enough_information_correct
    assert not score.sources_correct
