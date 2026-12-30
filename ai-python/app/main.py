from collections.abc import AsyncGenerator
from contextlib import asynccontextmanager
from typing import Annotated

from fastapi import Depends, FastAPI

from app.auth import CurrentUser, get_current_user
from app.chat import router as chat_router
from app.settings import get_settings
from app.tracing import create_tracer


# Code before yield runs when the app starts, and code after it when the app stops.
@asynccontextmanager
async def lifespan(app: FastAPI) -> AsyncGenerator[None]:
    tracer = create_tracer(get_settings())
    yield
    # Sends any records that are still waiting.
    tracer.shutdown()


app = FastAPI(title="OrderTriage AI Service", lifespan=lifespan)
app.include_router(chat_router)


@app.get("/health")
def health() -> dict[str, str]:
    return {"status": "UP"}


@app.get("/ai/me")
def me(user: Annotated[CurrentUser, Depends(get_current_user)]) -> CurrentUser:
    return user
