# HÉCATE EMPIRE — Read-only MCP Gateway (foundation)

This is an isolated development foundation for a private MCP gateway. It is intentionally **read-only** and uses a sanitized local project registry. It does not connect to Hatchable, GitHub, wallets, payment providers, game databases, or production APIs.

## Requirements

- Python 3.11+
- Install dependencies in a virtual environment: `python -m pip install -r requirements.txt`
- Run locally: `python server.py`
- MCP Streamable HTTP endpoint: `http://127.0.0.1:3000/mcp`

The server binds to loopback by default. Do not expose it to the internet or connect it to ChatGPT until authentication, TLS, authorization, rate limiting, audit logging, and deployment review are implemented.

## Tools exposed

- `list_projects`: returns sanitized project names, categories, and known public URLs.
- `get_project`: returns the same sanitized metadata for one project key.

No write tools are registered. No credentials are read. The registry is explicitly non-authoritative; update it only with non-sensitive public metadata.

## Safety boundary

- No database or production connector.
- No write, deploy, publish, payment, wallet, inventory, reward, or account operations.
- Unknown project keys are rejected.
- Output is allowlisted by `policy.py`; arbitrary registry fields are never returned.
- Tests use Python's standard library.

## Verification

Run: `python -m unittest discover -s tests -v`

Before any hosted use, add OAuth or another supported authentication mechanism, per-user authorization, security headers/host validation, rate limiting, structured audit logs, dependency scanning, and integration tests. See the official OpenAI MCP guidance and MCP SDK documentation.
