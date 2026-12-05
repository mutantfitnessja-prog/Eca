#!/usr/bin/env python3
"""Validate pinned third-party code provenance and retained licenses."""
from __future__ import annotations

import json
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
manifest_path = ROOT / "data" / "third-party-code.json"
manifest = json.loads(manifest_path.read_text(encoding="utf-8"))
assert manifest.get("schemaVersion") == 1, "Unsupported third-party code manifest schema"
sources = manifest.get("codeSources", [])
assert sources, "No third-party code provenance entries found"
seen = set()
for source in sources:
    source_id = source.get("id", "")
    assert source_id and source_id not in seen, f"Missing or duplicate source id: {source_id}"
    seen.add(source_id)
    assert re.fullmatch(r"[0-9a-f]{40}", source.get("commit", "")), f"Unpinned source commit: {source_id}"
    assert source.get("license") in {"Apache-2.0", "MIT", "BSD-2-Clause"}, f"License needs manual review: {source_id}"
    for key in ("licenseCopy", "noticeCopy"):
        relative = source.get(key, "")
        assert relative and (ROOT / relative).is_file(), f"Missing {key} for {source_id}: {relative}"
    for relative in source.get("adaptedFiles", []) + source.get("tests", []):
        assert (ROOT / relative).is_file(), f"Missing tracked file for {source_id}: {relative}"

print(f"Third-party code provenance valid: {len(sources)} source(s)")
