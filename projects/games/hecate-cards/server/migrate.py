"""Apply the checked-in PostgreSQL schema before starting the API."""
from __future__ import annotations

import asyncio
import os
from pathlib import Path
from urllib.parse import urlsplit, urlunsplit

import asyncpg


def migration_url(value: str) -> str:
    if value.startswith("postgres://"):
        return "postgresql://" + value[len("postgres://"):]
    if value.startswith("postgresql+asyncpg://"):
        return "postgresql://" + value[len("postgresql+asyncpg://"):]
    return value


async def main() -> None:
    raw_url = os.environ.get("DATABASE_URL", "")
    if not raw_url:
        raise RuntimeError("DATABASE_URL is required")
    url = migration_url(raw_url)
    parts = urlsplit(url)
    # asyncpg accepts SSL as a connection option, not libpq's sslmode query key.
    query = parts.query.replace("sslmode=require", "").strip("&")
    url = urlunsplit((parts.scheme, parts.netloc, parts.path, query, parts.fragment))
    connection = await asyncpg.connect(url, ssl="require" if "sslmode=require" in parts.query else None)
    try:
        root = Path(__file__).resolve().parents[1]
        for filename in ("000_core.sql", "001_accounts_economy.sql"):
            sql = (root / "database" / filename).read_text(encoding="utf-8")
            await connection.execute(sql)
            print(f"Applied {filename}")
    finally:
        await connection.close()


if __name__ == "__main__":
    asyncio.run(main())
