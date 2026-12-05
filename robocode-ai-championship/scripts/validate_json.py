"""Validate that every JSON file in the repository parses, and that the season
configuration contains the fields the tooling depends on.

Usage: python3 scripts/validate_json.py
Exit 0 when all JSON is valid; exit 1 otherwise.
"""
from __future__ import annotations

import json
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
SKIP_DIRS = {".git", "__pycache__", "node_modules"}
REQUIRED_CONFIG_KEYS = ("season", "participants", "format", "league_points", "tie_breakers", "submission")


def json_files(root: Path):
    for path in sorted(root.rglob("*.json")):
        if not any(part in SKIP_DIRS for part in path.parts):
            yield path


def main() -> int:
    failures = []
    count = 0
    for path in json_files(ROOT):
        count += 1
        try:
            data = json.loads(path.read_text(encoding="utf-8"))
        except (OSError, json.JSONDecodeError) as exc:
            failures.append(f"{path.relative_to(ROOT)}: {exc}")
            continue
        if path.name == "season-01.json":
            missing = [k for k in REQUIRED_CONFIG_KEYS if k not in data]
            if missing:
                failures.append(f"{path.relative_to(ROOT)}: missing keys {missing}")
    for line in failures:
        print("FAIL", line)
    print(f"checked {count} JSON files; {len(failures)} failure(s)")
    return 1 if failures else 0


if __name__ == "__main__":
    sys.exit(main())
