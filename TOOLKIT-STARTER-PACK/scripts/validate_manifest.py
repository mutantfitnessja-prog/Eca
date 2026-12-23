#!/usr/bin/env python3
"""Validate the HECATE starter manifest using only the Python standard library."""
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
manifest = json.loads((ROOT / "manifest.json").read_text(encoding="utf-8"))

assert manifest["schema_version"] == 1
assert manifest["policy"] == "evaluation_only_no_unattended_installs"
assert set(manifest["modules"]) == {"empire", "miner", "cards", "pet", "studio", "editorial"}
assert manifest["modules"]["miner"]["hec_is_internal_virtual_credit"] is True
assert manifest["modules"]["cards"]["separate_economy"] is True
assert manifest["modules"]["pet"]["separate_product"] is True

approved_statuses = {
    "integrated_in_ci_verified",
    "integrated_in_studio_ci_verified",
    "integrated_in_eca_ci_verified",
}
seen = set()
for tool in manifest["tools"]:
    assert tool["name"] and tool["source"].startswith("https://")
    assert (
        "candidate" in tool["status"]
        or tool["status"] == "ci_installation_configured_pending_first_run"
        or tool["status"] in approved_statuses
    ), f"unreviewed tool status: {tool['name']}: {tool['status']}"
    assert tool["name"] not in seen, f"duplicate tool: {tool['name']}"
    seen.add(tool["name"])

assert "unknown_zip_installers" in manifest["prohibited_without_review"]
print(f"OK: {len(seen)} tool records; six modules remain separated.")
