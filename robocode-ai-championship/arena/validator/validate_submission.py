"""Static screening of a robot submission directory.

This is a HEURISTIC check for the organizer. It is not a security boundary, and a
clean report does not prove that a robot is safe or compliant. See docs/SECURITY.md.

Usage:
    python3 arena/validator/validate_submission.py competitors/kilo/submission [--json]

Exit codes:
    0  no blocking findings (review findings may still be present)
    1  at least one blocking finding
    2  usage or I/O error
"""
from __future__ import annotations

import argparse
import json
import re
import sys
from dataclasses import asdict, dataclass
from pathlib import Path
from typing import Any

DEFAULT_MAX_TOTAL_BYTES = 1024 * 1024
REQUIRED_FILES = ("submission.json", "README.md")
REQUIRED_SUBMISSION_KEYS = ("participant", "code", "robot_name", "robot_class", "autonomy")

# Blocking rules: any match fails the submission until the organizer reviews it.
BLOCKING_RULES: list[tuple[str, re.Pattern[str], str]] = [
    ("network", re.compile(r"\bjava\.net\b|\bjava\.nio\.channels\b|\bHttpURLConnection\b|\bSocket\b|\bServerSocket\b"),
     "network API usage"),
    ("process", re.compile(r"\bProcessBuilder\b|\bRuntime\.getRuntime\s*\(|\.exec\s*\("),
     "process execution"),
    ("reflection", re.compile(r"\bjava\.lang\.reflect\b|\bClass\.forName\b|\bgetDeclaredMethod\b|\bsetAccessible\b|\bMethodHandles\b"),
     "reflection"),
    ("internal-api", re.compile(r"\bsun\.|\bjdk\.internal\b|\bsun\.misc\b"),
     "internal JDK or sun.* API"),
    ("native", re.compile(r"\bnative\s+[\w<>\[\]]+\s+\w+\s*\(|\bSystem\.load(Library)?\s*\("),
     "native code"),
    ("classloader", re.compile(r"\bClassLoader\b|\bURLClassLoader\b"),
     "custom class loading"),
]

# Review rules: reported for the organizer's attention but do not fail the check.
REVIEW_RULES: list[tuple[str, re.Pattern[str], str]] = [
    ("file-io", re.compile(r"\bjava\.io\.File\w*\b|\bnew\s+File\s*\(|\bFiles\.\w+\s*\(|\bjava\.nio\.file\b|\bFileWriter\b|\bFileOutputStream\b"),
     "file-system access; confirm it is confined to the robot data directory"),
    ("exit", re.compile(r"\bSystem\.exit\s*\("),
     "System.exit call"),
    ("threads", re.compile(r"\bnew\s+Thread\s*\(|\bExecutorService\b|\bCompletableFuture\b"),
     "thread creation; confirm it cannot outlive the round"),
]

COMMENT_PATTERN = re.compile(r"//[^\n]*|/\*.*?\*/", re.DOTALL)


@dataclass
class Finding:
    severity: str  # "error" or "review"
    rule: str
    file: str
    line: int | None
    message: str


def strip_comments(source: str) -> str:
    """Replace comments with spaces, keeping line numbers intact."""
    def blank(match: re.Match[str]) -> str:
        return re.sub(r"[^\n]", " ", match.group(0))
    return COMMENT_PATTERN.sub(blank, source)


def scan_source(relative: str, source: str) -> list[Finding]:
    findings: list[Finding] = []
    code = strip_comments(source)
    lines = code.splitlines()
    for severity, rules in (("error", BLOCKING_RULES), ("review", REVIEW_RULES)):
        for rule_name, pattern, message in rules:
            for number, line in enumerate(lines, start=1):
                if pattern.search(line):
                    findings.append(Finding(severity, rule_name, relative, number, message))
    return findings


def check_submission(root: Path, max_total_bytes: int = DEFAULT_MAX_TOTAL_BYTES) -> dict[str, Any]:
    findings: list[Finding] = []

    def error(rule: str, file: str, message: str, line: int | None = None) -> None:
        findings.append(Finding("error", rule, file, line, message))

    if not root.is_dir():
        error("layout", str(root), "submission directory does not exist")
        return _report(root, findings)

    for name in REQUIRED_FILES:
        if not (root / name).is_file():
            error("layout", name, f"required file '{name}' is missing")
    src = root / "src"
    if not src.is_dir():
        error("layout", "src/", "required directory 'src/' is missing")

    java_files = sorted(src.rglob("*.java")) if src.is_dir() else []
    if not java_files:
        error("layout", "src/", "no .java source files found")

    metadata: dict[str, Any] | None = None
    submission_path = root / "submission.json"
    if submission_path.is_file():
        try:
            metadata = json.loads(submission_path.read_text(encoding="utf-8"))
        except json.JSONDecodeError as exc:
            error("metadata", "submission.json", f"invalid JSON: {exc}")
    if metadata is not None:
        for key in REQUIRED_SUBMISSION_KEYS:
            if key not in metadata:
                error("metadata", "submission.json", f"missing key '{key}'")
        autonomy = metadata.get("autonomy", {})
        if isinstance(autonomy, dict) and autonomy.get("human_wrote_or_edited_source") is not False:
            error("autonomy", "submission.json",
                  "autonomy.human_wrote_or_edited_source must be the boolean false for a genuine entry")
        robot_class = metadata.get("robot_class")
        if isinstance(robot_class, str) and robot_class:
            simple = robot_class.split(".")[-1]
            declaration = re.compile(rf"\bclass\s+{re.escape(simple)}\s+extends\s+\w+")
            matches = [f for f in java_files if declaration.search(strip_comments(_read(f)))]
            if not matches:
                error("metadata", "submission.json",
                      f"no source file declares 'class {simple} extends ...'")
        else:
            error("metadata", "submission.json", "robot_class must be a non-empty string")

    total = 0
    for path in sorted(p for p in root.rglob("*") if p.is_file()):
        relative = path.relative_to(root).as_posix()
        size = path.stat().st_size
        total += size
        if path.suffix in (".class", ".jar"):
            error("artifact", relative, "compiled artifacts must not be submitted")

    if total > max_total_bytes:
        error("size", ".", f"total size {total} bytes exceeds limit {max_total_bytes}")

    for path in java_files:
        relative = path.relative_to(root).as_posix()
        findings.extend(scan_source(relative, _read(path)))

    return _report(root, findings, total)


def _read(path: Path) -> str:
    return path.read_text(encoding="utf-8", errors="replace")


def _report(root: Path, findings: list[Finding], total_bytes: int = 0) -> dict[str, Any]:
    blocking = [f for f in findings if f.severity == "error"]
    return {
        "submission": str(root),
        "status": "fail" if blocking else "pass",
        "total_bytes": total_bytes,
        "blocking_count": len(blocking),
        "review_count": len(findings) - len(blocking),
        "findings": [asdict(f) for f in findings],
        "disclaimer": "Heuristic static screening only. Not a security boundary.",
    }


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="Statically screen a robot submission.")
    parser.add_argument("submission", type=Path, help="path to the submission directory")
    parser.add_argument("--json", action="store_true", help="print the report as JSON")
    parser.add_argument("--max-bytes", type=int, default=DEFAULT_MAX_TOTAL_BYTES)
    args = parser.parse_args(argv)

    try:
        report = check_submission(args.submission, args.max_bytes)
    except OSError as exc:
        print(f"error: {exc}", file=sys.stderr)
        return 2

    if args.json:
        print(json.dumps(report, indent=2))
    else:
        print(f"status: {report['status']}  blocking: {report['blocking_count']}  review: {report['review_count']}")
        for f in report["findings"]:
            loc = f"{f['file']}:{f['line']}" if f["line"] else f["file"]
            print(f"  [{f['severity']}] {f['rule']} {loc} — {f['message']}")
    return 1 if report["blocking_count"] else 0


if __name__ == "__main__":
    raise SystemExit(main())
