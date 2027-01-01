import re

from psycopg import Connection
from psycopg.rows import class_row
from pydantic import BaseModel

from app.gateway import ModelGateway


class Sop(BaseModel):
    title: str
    sections: list[str]


class SopSection(BaseModel):
    id: int
    title: str
    content: str


def split_sop(text: str) -> Sop:
    first_part, *sections = re.split(r"^## ", text, flags=re.MULTILINE)
    title = first_part.removeprefix("# ").strip()

    if not first_part.startswith("# ") or "\n" in title or not sections:
        raise ValueError("An SOP needs one '# ' title, then '## ' sections")
    return Sop(title=title, sections=[section.strip() for section in sections])


def save_sop(
    connection: Connection,
    tenant_id: int | None,
    sop: Sop,
    embeddings: list[list[float]],
) -> None:
    row = connection.execute(
        """
        INSERT INTO ai.knowledge_documents (tenant_id, title)
        VALUES (%s, %s)
        ON CONFLICT (tenant_id, title)
        DO UPDATE SET status = 'ACTIVE', updated_at = now()
        RETURNING id
        """,
        (tenant_id, sop.title),
    ).fetchone()
    document_id = row[0]

    # Removes the old sections, so importing again never leaves outdated ones.
    connection.execute(
        "DELETE FROM ai.document_chunks WHERE document_id = %s", (document_id,)
    )
    for position, (section, embedding) in enumerate(
        zip(sop.sections, embeddings, strict=True)
    ):
        connection.execute(
            """
            INSERT INTO ai.document_chunks (document_id, position, content, embedding)
            VALUES (%s, %s, %s, %s::vector)
            """,
            (document_id, position, section, str(embedding)),
        )


def archive_missing_sops(
    connection: Connection, tenant_id: int | None, titles: list[str]
) -> None:

    connection.execute(
        """
        UPDATE ai.knowledge_documents
        SET status = 'ARCHIVED', updated_at = now()
        WHERE tenant_id IS NOT DISTINCT FROM %s
          AND status = 'ACTIVE'
          AND title <> ALL(%s)
        """,
        (tenant_id, titles),
    )


def search_sops(
    connection: Connection,
    gateway: ModelGateway,
    tenant_id: int,
    question: str,
    limit: int = 8,
) -> list[SopSection]:
    # The format Gemini recommends for a search question.
    [embedding] = gateway.embed([f"task: search result | query: {question}"])

    with connection.cursor(row_factory=class_row(SopSection)) as cursor:
        return cursor.execute(
            """
            SELECT c.id, d.title, c.content
            FROM ai.document_chunks c
            JOIN ai.knowledge_documents d ON d.id = c.document_id
            WHERE (d.tenant_id = %s OR d.tenant_id IS NULL) AND d.status = 'ACTIVE'
            ORDER BY c.embedding <=> %s::vector
            LIMIT %s
            """,
            (tenant_id, str(embedding), limit),
        ).fetchall()
