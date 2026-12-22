#!/usr/bin/env python3
"""Validate the legal-source inventory for HÉCATE PET assets."""
from __future__ import annotations

import json
import re
import sys
from pathlib import Path

manifest_path = Path(__file__).resolve().parents[1] / "data" / "asset-sources.json"
data = json.loads(manifest_path.read_text(encoding="utf-8"))

assert data.get("schemaVersion") == 1, "Unsupported asset manifest schema"
policy = data.get("policy", {})
assert policy.get("preferredLicense") == "CC0-1.0", "CC0 must remain the preferred license"
assert policy.get("requireOriginalAuthorSource") is True, "Original source metadata must be required"
assert policy.get("requireLicenseFileAndSha256BeforeShipping") is True, "Release license/hash gate must remain enabled"
assert policy.get("runtimeAssetsMustBeLocal") is True, "Runtime assets must remain local"

sources = data.get("sources", [])
ids = [item.get("id") for item in sources]
assert all(ids), "Every asset source needs an id"
assert len(ids) == len(set(ids)), "Duplicate asset source id"

for item in sources:
    license_name = item.get("declaredLicense")
    status = item.get("status")
    assert status in {
        "selected-not-downloaded",
        "candidate-license-check-required",
        "import-script-added-not-executed",
        "imported-not-integrated",
        "integrated-unverified",
        "verified-integrated",
    }, f"Unexpected status for {item['id']}: {status}"
    if item.get("upstreamRepository"):
        assert license_name == "CC0-1.0", f"Non-CC0 pack cannot use the CC0 importer: {item['id']}"
        assert re.fullmatch(r"[0-9a-f]{40}", item.get("upstreamCommit", "")), f"Missing immutable upstream commit: {item['id']}"
        assert item.get("upstreamPath"), f"Missing upstream path: {item['id']}"
        assert set(item.get("licenseFiles", [])) >= {"License.txt", "SOURCE.md"}, f"Missing retained license metadata: {item['id']}"


code_manifest_path = Path(__file__).resolve().parents[1] / "data" / "third-party-code.json"
code_data = json.loads(code_manifest_path.read_text(encoding="utf-8"))
assert code_data.get("schemaVersion") == 1, "Unsupported third-party code manifest schema"
code_sources = code_data.get("codeSources", [])
assert code_sources, "Third-party code reuse needs provenance records"
for item in code_sources:
    assert re.fullmatch(r"[0-9a-f]{40}", item.get("commit", "")), f"Missing pinned code commit: {item.get('id')}"
    assert item.get("license") in {"Apache-2.0", "MIT", "BSD-2-Clause"}, f"Review non-permissive code license: {item.get('id')}"
    for key in ("licenseCopy", "noticeCopy"):
        relative = item.get(key)
        assert relative and (manifest_path.parents[1] / relative).is_file(), f"Missing third-party {key}: {item.get('id')}"
    for relative in item.get("adaptedFiles", []) + item.get("tests", []):
        assert (manifest_path.parents[1] / relative).is_file(), f"Missing adapted code/test file: {relative}"

print(f"Asset source inventory valid: {len(sources)} source entries")
print(f"Third-party code provenance valid: {len(code_sources)} code source(s)")
