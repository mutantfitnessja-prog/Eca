# HÉCATE CARDS API boundary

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

## Production integration requirement

This package intentionally has no in-memory production repository and no
hard-coded authentication implementation. A production composition root must
provide:

1. A real token verifier backed by the account/session service.
2. A persistent PostgreSQL repository.
3. A transaction that locks the match row, loads the current state, applies the
   deterministic engine transition, persists the new state and processed action
   ID, and commits atomically.
4. Rate limits, request tracing, WSS/WebSocket authorization and operational
   monitoring before public deployment.

The test suite uses an in-memory repository only to verify the API boundary.
It does not prove database concurrency safety or production authentication.
