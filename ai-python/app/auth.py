from typing import Annotated

import jwt
from fastapi import Depends, HTTPException
from fastapi.security import HTTPAuthorizationCredentials, HTTPBearer
from pydantic import BaseModel

from app.settings import Settings, get_settings

ISSUER = "ordertriage"

bearer = HTTPBearer()


class CurrentUser(BaseModel):
    user_id: int
    tenant_id: int
    roles: list[str]


def get_current_user(
    credentials: Annotated[HTTPAuthorizationCredentials, Depends(bearer)],
    settings: Annotated[Settings, Depends(get_settings)],
) -> CurrentUser:
    public_key = f"-----BEGIN PUBLIC KEY-----\n{settings.jwt_public_key}\n-----END PUBLIC KEY-----"

    try:
        claims = jwt.decode(
            credentials.credentials,
            public_key,
            # Fixed here, so a token can't choose a weaker check for itself.
            algorithms=["RS256"],
            issuer=ISSUER,
            options={"require": ["exp", "iss", "sub", "tenant_id", "roles"]},
        )
    except jwt.InvalidTokenError as error:
        # The same message for every problem, so attackers learn nothing from it.
        raise HTTPException(
            status_code=401,
            detail="Invalid or expired token",
            headers={"WWW-Authenticate": "Bearer"},
        ) from error

    return CurrentUser(
        user_id=claims["sub"], tenant_id=claims["tenant_id"], roles=claims["roles"]
    )
