from typing import Annotated

from fastapi import Depends, FastAPI

from app.auth import CurrentUser, get_current_user

app = FastAPI(title="OrderTriage AI Service")


@app.get("/health")
def health() -> dict[str, str]:
    return {"status": "UP"}


@app.get("/ai/me")
def me(user: Annotated[CurrentUser, Depends(get_current_user)]) -> CurrentUser:
    return user
