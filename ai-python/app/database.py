import psycopg
from psycopg import Connection

from app.settings import Settings


def connect(settings: Settings) -> Connection:
    return psycopg.connect(
        host=settings.db_host,
        port=settings.db_port,
        dbname=settings.db_name,
        user="ordertriage_ai",
        password=settings.ai_db_password.get_secret_value(),
    )
