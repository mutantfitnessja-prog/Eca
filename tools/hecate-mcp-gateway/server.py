"""Local, read-only HÉCATE MCP gateway prototype. No production integrations."""
import json
import os
from pathlib import Path

from mcp.server.fastmcp import FastMCP
from policy import public_project, safe_project_key

ROOT = Path(__file__).resolve().parent
REGISTRY_PATH = ROOT / "project_registry.json"
PORT = int(os.environ.get("PORT", "3000"))

server = FastMCP(
    "hecate-empire-readonly",
    instructions=(
        "This gateway is read-only and returns sanitized project metadata only. "
        "Never infer permission to perform writes, deployments, payments, or account changes."
    ),
    host="127.0.0.1",
    port=PORT,
    stateless_http=True,
    json_response=True,
)


def load_registry():
    return json.loads(REGISTRY_PATH.read_text(encoding="utf-8"))


@server.tool()
def list_projects() -> list[dict]:
    """List sanitized HÉCATE project metadata. Read-only; no private data."""
    registry = load_registry()
    return [public_project(key, value) for key, value in sorted(registry.items())]


@server.tool()
def get_project(project_key: str) -> dict:
    """Get sanitized metadata for one known HÉCATE project key."""
    if not safe_project_key(project_key):
        raise ValueError("Unknown project key")
    registry = load_registry()
    if project_key not in registry:
        raise ValueError("Unknown project key")
    return public_project(project_key, registry[project_key])


if __name__ == "__main__":
    server.run(transport="streamable-http")
