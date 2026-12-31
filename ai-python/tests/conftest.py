from pathlib import Path

import psycopg
import pytest
from testcontainers.community.postgres import PostgresContainer

MIGRATIONS = Path(__file__).parents[2] / "backend-java/src/main/resources/db/migration"


# Starts one temporary database for the whole test run.
@pytest.fixture(scope="session")
def database():
    with PostgresContainer("pgvector/pgvector:pg18", driver=None) as postgres:
        with psycopg.connect(postgres.get_connection_url()) as connection:
            # Flyway normally creates this schema.
            connection.execute("CREATE SCHEMA business")
            for number in range(1, 6):
                file = next(MIGRATIONS.glob(f"V{number}__*.sql"))
                sql = file.read_text().replace("${ai_db_password}", "test")
                connection.execute(sql)
            connection.execute(
                "INSERT INTO business.tenants (name) VALUES ('Store 1'), ('Store 2')"
            )
        yield postgres


# Signs in as the AI user and undoes each test's changes.
@pytest.fixture
def connection(database):
    with psycopg.connect(
        host=database.get_container_host_ip(),
        port=database.get_exposed_port(5432),
        dbname=database.dbname,
        user="ordertriage_ai",
        password="test",
    ) as connection:
        yield connection
        connection.rollback()
