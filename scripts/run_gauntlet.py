#!/usr/bin/env python3
"""Compile Season 1 competitors + army bots and run the Champions Gauntlet battle.

Produces dashboard/army-standings.json from Robocode's headless -results output.
"""
from __future__ import annotations

import argparse
import json
import os
import re
import shutil
import subprocess
import sys
import tempfile
from datetime import datetime, timezone
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
LINE_RE = re.compile(
    r"^\s*(\d+)(?:st|nd|rd|th):\s+(.+?)\t+(\d+)\s+\((\d+)%\)\t+(\d+)\t+(\d+)\t+(\d+)\t+(\d+)\t+(\d+)\t+(\d+)\t+(\d+)\t+(\d+)\t+(\d+)"
)


def parse_results_text(text: str) -> list[dict]:
    """Parse Robocode -results output lines into structured standings records."""
    rows: list[dict] = []
    for raw in text.splitlines():
        m = LINE_RE.match(raw)
        if not m:
            continue
        rows.append({
            "rank": int(m.group(1)),
            "robot": m.group(2).strip(),
            "total_score": int(m.group(3)),
            "score_pct": int(m.group(4)),
            "survival": int(m.group(5)),
            "surv_bonus": int(m.group(6)),
            "bullet_dmg": int(m.group(7)),
            "bullet_bonus": int(m.group(8)),
            "ram_dmg": int(m.group(9)),
            "ram_bonus": int(m.group(10)),
            "firsts": int(m.group(11)),
            "seconds": int(m.group(12)),
            "thirds": int(m.group(13)),
        })
    return rows


def compile_competitors(robocode_jar: Path, robots_dir: Path) -> None:
    """Compile all Season 1 competitor Java sources into robots_dir."""
    java_files = sorted((ROOT / "competitors").glob("*/submission/src/**/*.java"))
    if not java_files:
        java_files = sorted((ROOT / "competitors").rglob("submission/src/*.java"))
    else:
        # Include top-level files too (e.g. CopilotPulse.java)
        all_files = set(java_files) | set((ROOT / "competitors").glob("*/submission/src/*.java"))
        java_files = sorted(all_files)

    if not java_files:
        raise RuntimeError("No competitor Java files found under competitors/*/submission/src")

    cmd = [
        "javac", "--release", "8", "-cp", str(robocode_jar),
        "-d", str(robots_dir), *[str(p) for p in java_files],
    ]
    subprocess.run(cmd, check=True)

    # Copy any .properties alongside competitor submissions
    for prop in (ROOT / "competitors").glob("*/submission/**/*.properties"):
        shutil.copy2(prop, robots_dir / prop.name)


def deploy_army(robots_dir: Path) -> None:
    """Copy compiled army classes into robots_dir/army."""
    army_bin = ROOT / "army" / "bin" / "army"
    if not army_bin.is_dir():
        raise RuntimeError(f"Missing compiled army classes at {army_bin}; run army/build.sh first")
    dest = robots_dir / "army"
    if dest.exists():
        shutil.rmtree(dest)
    dest.mkdir(parents=True, exist_ok=True)
    for pkg in army_bin.iterdir():
        if pkg.is_dir() and pkg.name != "test":
            shutil.copytree(pkg, dest / pkg.name)


def run_battle(robocode_home: Path, battle_file: Path, rounds: int, out_json: Path) -> list[dict]:
    """Run headless Robocode battle and write parsed JSON standings."""
    robocode_jar = robocode_home / "libs" / "robocode.jar"
    if not robocode_jar.is_file():
        raise FileNotFoundError(f"robocode.jar not found at {robocode_jar}")

    robots_dir = robocode_home / "robots"
    compile_competitors(robocode_jar, robots_dir)
    deploy_army(robots_dir)

    db_file = robots_dir / "robot.database"
    if db_file.exists():
        db_file.unlink()

    with tempfile.TemporaryDirectory() as tmp:
        tmp_path = Path(tmp)
        tmp_battle = tmp_path / "gauntlet.battle"
        battle_txt = battle_file.read_text(encoding="utf-8")
        battle_txt = re.sub(
            r"^robocode\.battle\.numRounds=.*$",
            f"robocode.battle.numRounds={rounds}",
            battle_txt,
            flags=re.MULTILINE,
        )
        tmp_battle.write_text(battle_txt, encoding="utf-8")
        results_txt = tmp_path / "results.txt"

        robocode_sh = robocode_home / "robocode.sh"
        subprocess.run(
            [str(robocode_sh), "-nodisplay", "-battle", str(tmp_battle), "-results", str(results_txt)],
            cwd=str(robocode_home),
            check=True,
        )
        parsed = parse_results_text(results_txt.read_text(encoding="utf-8"))

    payload = {
        "battle": battle_file.name,
        "rounds": rounds,
        "generated_at_utc": datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ"),
        "standings": parsed,
    }
    out_json.parent.mkdir(parents=True, exist_ok=True)
    out_json.write_text(json.dumps(payload, indent=2) + "\n", encoding="utf-8")
    return parsed


def main() -> int:
    parser = argparse.ArgumentParser(description="Run Army vs Season 1 Champions Gauntlet")
    parser.add_argument(
        "--robocode-home",
        type=Path,
        default=Path(os.environ.get("ROBOCODE_HOME", "")),
        help="Path to extracted Robocode directory containing libs/robocode.jar",
    )
    parser.add_argument(
        "--battle",
        type=Path,
        default=ROOT / "army" / "battles" / "champions_gauntlet.battle",
    )
    parser.add_argument("--rounds", type=int, default=10)
    parser.add_argument(
        "--out",
        type=Path,
        default=ROOT / "dashboard" / "army-standings.json",
    )
    args = parser.parse_args()

    rows = run_battle(args.robocode_home, args.battle, args.rounds, args.out)
    print(f"Wrote {len(rows)} standings rows to {args.out}")
    for r in rows:
        print(f"  {r['rank']}. {r['robot']} — {r['total_score']} pts ({r['firsts']} wins)")
    return 0 if rows else 1


if __name__ == "__main__":
    sys.exit(main())
