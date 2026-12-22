# HÉCATE CARDS API and persistence

The FastAPI application exposes:
- `GET /health`
- `POST /matches/{match_id}/actions`

The action endpoint:
- Requires a Bearer token.
- Resolves the acting player through an injected token authenticator.
- Rejects client-supplied actor identity.
- Validates the action shape.
- Calls the repository's atomic action method.
- Returns a public match view without either player's hand or deck contents.

## Persistent match repository

`SqlAlchemyMatchRepository` is implemented in `persistence.py`. It:
- Locks the match row using `SELECT ... FOR UPDATE`.
- Loads and reconstructs the deterministic match state.
- Applies the action through the core rules engine.
- Persists the updated state, version and action audit record in one transaction.
- Uses the processed action IDs to make retries idempotent.

Apply `database/000_core.sql` before `database/001_accounts_economy.sql`.

Runtime dependencies are listed in `requirements-runtime.txt`. The production composition root in `app_factory.py` wires the SQLAlchemy repository
to FastAPI and uses `SecurityService.verify_access_token` for Bearer-token checks.
It requires `DATABASE_URL` using `postgresql+asyncpg://` and
`HECATE_JWT_SECRET` with at least 32 bytes. Start with
`uvicorn server.main:app` after applying migrations and configuring secrets.

## Production integration requirements

Before public deployment:
1. Configure PostgreSQL and apply migrations.
2. Connect the repository to the API composition root.
3. Implement account/session verification and refresh-token rotation.
4. Configure TLS/WSS, rate limits, request tracing and operational monitoring.
5. Test row-lock behavior and recovery against a real PostgreSQL instance.

The automated persistence tests use SQLite to validate serialization, state
updates and idempotent retries. They do not prove PostgreSQL row-lock concurrency
behavior. Password hashing (Argon2id), short-lived access JWTs and hashed opaque
refresh-token primitives are available, but account registration, email
verification, refresh-token persistence/rotation and password recovery are not
implemented. WebSocket matchmaking and public deployment are not implemented.
