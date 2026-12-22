"""Credential primitives for the account service.

Persistence of refresh-token hashes and account lifecycle endpoints are supplied
by the account repository/API layer; this module never stores secrets itself.
"""
from __future__ import annotations

import hashlib
import hmac
import secrets
import time
from dataclasses import dataclass

import jwt
from pwdlib import PasswordHash


@dataclass(frozen=True)
class IssuedRefreshToken:
    raw_token: str
    token_hash: str


class SecurityService:
    def __init__(
        self,
        signing_secret: str,
        issuer: str = "hecate-cards",
        access_ttl_seconds: int = 900,
    ):
        if len(signing_secret.encode("utf-8")) < 32:
            raise ValueError("Signing secret must contain at least 32 bytes")
        if access_ttl_seconds < 60:
            raise ValueError("Access token lifetime must be at least 60 seconds")
        self.signing_secret = signing_secret
        self.issuer = issuer
        self.access_ttl_seconds = access_ttl_seconds
        self.password_hasher = PasswordHash.recommended()

    def hash_password(self, password: str) -> str:
        if not isinstance(password, str) or not 12 <= len(password) <= 1024:
            raise ValueError("Password length must be between 12 and 1024 characters")
        return self.password_hasher.hash(password)

    def verify_password(self, password: str, stored_hash: str) -> bool:
        if not isinstance(password, str) or not isinstance(stored_hash, str):
            return False
        try:
            return self.password_hasher.verify(password, stored_hash)
        except Exception:
            return False

    def issue_access_token(self, player_id: str) -> str:
        if not player_id:
            raise ValueError("player_id is required")
        now = int(time.time())
        payload = {
            "iss": self.issuer,
            "sub": player_id,
            "iat": now,
            "exp": now + self.access_ttl_seconds,
            "jti": secrets.token_urlsafe(16),
            "token_use": "access",
        }
        return jwt.encode(payload, self.signing_secret, algorithm="HS256")

    def verify_access_token(self, token: str) -> str | None:
        if not isinstance(token, str) or not token:
            return None
        try:
            payload = jwt.decode(
                token,
                self.signing_secret,
                algorithms=["HS256"],
                issuer=self.issuer,
                options={"require": ["iss", "sub", "iat", "exp", "jti", "token_use"]},
            )
        except jwt.InvalidTokenError:
            return None
        if payload.get("token_use") != "access":
            return None
        subject = payload.get("sub")
        return subject if isinstance(subject, str) and subject else None

    @staticmethod
    def issue_refresh_token() -> IssuedRefreshToken:
        raw = secrets.token_urlsafe(48)
        digest = hashlib.sha256(raw.encode("utf-8")).hexdigest()
        return IssuedRefreshToken(raw_token=raw, token_hash=digest)

    @staticmethod
    def verify_refresh_token(raw_token: str, stored_hash: str) -> bool:
        if not isinstance(raw_token, str) or not isinstance(stored_hash, str):
            return False
        digest = hashlib.sha256(raw_token.encode("utf-8")).hexdigest()
        return hmac.compare_digest(digest, stored_hash)
