import pytest

from app.sops import Sop, archive_missing_sops, save_sop, split_sop

EMBEDDING = [0.5] * 768


def save(connection, tenant_id, title, *sections):
    sop = Sop(title=title, sections=list(sections))
    save_sop(connection, tenant_id, sop, [EMBEDDING] * len(sections))


def saved_sections(connection):
    return connection.execute(
        """
        SELECT d.tenant_id, d.title, c.position, c.content
        FROM ai.knowledge_documents d
        JOIN ai.document_chunks c ON c.document_id = d.id
        ORDER BY d.tenant_id, d.title, c.position
        """
    ).fetchall()


@pytest.mark.parametrize(
    "text",
    ["", "# Only a title", "## No title\n\nWait.", "# Title\n\nLost\n\n## A\n\nB"],
)
def test_rejects_a_badly_written_sop(text):
    with pytest.raises(ValueError):
        split_sop(text)


def test_importing_again_replaces_the_old_sections(connection):
    save(connection, 1, "Low stock", "Old 1", "Old 2")
    save(connection, 1, "Low stock", "New")

    assert saved_sections(connection) == [(1, "Low stock", 0, "New")]


def test_archives_only_the_same_stores_missing_sops(connection):
    save(connection, 1, "Kept", "Text")
    save(connection, 1, "Removed", "Text")
    save(connection, 2, "Other store", "Text")
    save(connection, None, "Shared", "Text")

    archive_missing_sops(connection, 1, ["Kept"])

    archived = connection.execute(
        "SELECT title FROM ai.knowledge_documents WHERE status = 'ARCHIVED'"
    ).fetchall()
    assert archived == [("Removed",)]


def test_splits_an_sop_into_sections():
    text = "# Low stock\n\n## What to do\n\nWait.\n\n## Limits\n\nNone."
    sop = split_sop(text)

    assert sop.title == "Low stock"
    assert sop.sections == ["What to do\n\nWait.", "Limits\n\nNone."]


def test_stores_can_use_the_same_title(connection):
    save(connection, 1, "Low stock", "Store 1 rule")
    save(connection, 2, "Low stock", "Store 2 rule")

    assert saved_sections(connection) == [
        (1, "Low stock", 0, "Store 1 rule"),
        (2, "Low stock", 0, "Store 2 rule"),
    ]
