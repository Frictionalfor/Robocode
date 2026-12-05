"""Check that essential documents exist and that relative Markdown links resolve.

Usage: python3 scripts/check_docs.py
Exit 0 on success; exit 1 otherwise.
"""
from __future__ import annotations

import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
REQUIRED = [
    "README.md", "CONTRIBUTING.md", "RULES.md", "AGENTS.md", "LICENSE", ".gitignore",
    "docs/ARCHITECTURE.md", "docs/TOURNAMENT_PROTOCOL.md", "docs/SCORING.md", "docs/SECURITY.md",
    "docs/ROADMAP.md", "docs/AGENT_SETUP.md", "docs/RUNBOOK.md", "docs/FAIRNESS_CHECKLIST.md",
    "agents/KILO.md", "agents/ANTIGRAVITY.md", "agents/CODEX.md", "agents/COPILOT.md",
    "prompts/COMMON_CHALLENGE_PROMPT.md", "prompts/PROMPT_KILO.md", "prompts/PROMPT_ANTIGRAVITY.md",
    "prompts/PROMPT_CODEX.md", "prompts/PROMPT_COPILOT.md",
    "config/season-01.json", "templates/submission.json", "templates/battle-record.json",
]
LINK = re.compile(r"\[[^\]]*\]\(([^)\s]+)\)")


def main() -> int:
    errors = []
    for rel in REQUIRED:
        if not (ROOT / rel).is_file():
            errors.append(f"missing required file: {rel}")
    for md in sorted(ROOT.rglob("*.md")):
        if any(part in {".git", "node_modules"} for part in md.parts):
            continue
        text = md.read_text(encoding="utf-8")
        for target in LINK.findall(text):
            if target.startswith(("http://", "https://", "mailto:", "#")):
                continue
            path_part = target.split("#", 1)[0]
            if not path_part:
                continue
            if not (md.parent / path_part).exists():
                errors.append(f"{md.relative_to(ROOT)}: broken link -> {target}")
    for err in errors:
        print("FAIL", err)
    print(f"documentation check: {len(errors)} problem(s)")
    return 1 if errors else 0


if __name__ == "__main__":
    sys.exit(main())
