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

Runtime dependencies are listed in `requirements-runtime.txt`. The API is created
with dependency injection; the deployment must supply an async SQLAlchemy session
factory and a real token verifier.

## Production integration requirements

Before public deployment:
1. Configure PostgreSQL and apply migrations.
2. Connect the repository to the API composition root.
3. Implement account/session verification and refresh-token rotation.
4. Configure TLS/WSS, rate limits, request tracing and operational monitoring.
5. Test row-lock behavior and recovery against a real PostgreSQL instance.

The automated persistence tests use SQLite to validate serialization, atomic
state updates and idempotent retries. They do not prove PostgreSQL concurrency
behavior. WebSocket matchmaking and deployment are not implemented yet.
