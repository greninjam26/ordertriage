from collections.abc import Generator
from typing import Annotated

import psycopg
from fastapi import Depends
from psycopg import Connection

from app.settings import Settings, get_settings


def connect(settings: Settings) -> Connection:
    return psycopg.connect(
        host=settings.db_host,
        port=settings.db_port,
        dbname=settings.db_name,
        user="ordertriage_ai",
        password=settings.ai_db_password.get_secret_value(),
    )


# Gives each request its own connection and closes it afterwards.
def get_connection(
    settings: Annotated[Settings, Depends(get_settings)],
) -> Generator[Connection]:
    with connect(settings) as connection:
        yield connection
