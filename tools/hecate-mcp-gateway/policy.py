"""Allowlist-only response shaping for the HÉCATE read-only MCP gateway."""
import re

ALLOWED_FIELDS = ("name", "category", "public_url", "status_label")


def safe_project_key(value: str) -> bool:
    return isinstance(value, str) and bool(re.fullmatch(r"[a-z][a-z0-9-]{1,30}", value))


def public_project(key: str, record: dict) -> dict:
    if not safe_project_key(key) or not isinstance(record, dict):
        raise ValueError("Invalid project record")
    result = {"key": key}
    for field in ALLOWED_FIELDS:
        value = record.get(field)
        if isinstance(value, str) and len(value) <= 300:
            result[field] = value
    return result
