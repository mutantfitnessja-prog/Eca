"""Production composition root for the HÉCATE CARDS HTTP API."""
from __future__ import annotations

from collections.abc import Mapping
import os

from sqlalchemy.ext.asyncio import async_sessionmaker, create_async_engine

from server.api import create_app
from server.persistence import SqlAlchemyMatchRepository
from server.security import SecurityService


def _sqlalchemy_database_url(value: str) -> str:
    """Normalize Render's standard PostgreSQL URL for the asyncpg driver."""
    if value.startswith("postgres://"):
        return "postgresql+asyncpg://" + value[len("postgres://"):]
    if value.startswith("postgresql://"):
        return "postgresql+asyncpg://" + value[len("postgresql://"):]
    return value


def build_app(environ: Mapping[str, str] | None = None):
    values = os.environ if environ is None else environ
    database_url = _sqlalchemy_database_url(values.get("DATABASE_URL", ""))
    signing_secret = values.get("HECATE_JWT_SECRET", "")

    if not database_url.startswith("postgresql+asyncpg://"):
        raise RuntimeError("DATABASE_URL must be a PostgreSQL URL")
    if len(signing_secret.encode("utf-8")) < 32:
        raise RuntimeError("HECATE_JWT_SECRET must contain at least 32 bytes")

    engine = create_async_engine(database_url, pool_pre_ping=True)
    sessions = async_sessionmaker(engine, expire_on_commit=False)
    repository = SqlAlchemyMatchRepository(sessions)
    security = SecurityService(signing_secret)

    app = create_app(repository, security.verify_access_token)
    app.state.db_engine = engine
    app.state.security_service = security
    app.router.add_event_handler("shutdown", engine.dispose)
    return app
