"""M2 tournament runner — executes schedule battles via Robocode Control API.

Usage:
    python3 arena/controller/run_battles.py --battle S01-M1-A-R01   # single battle
    python3 arena/controller/run_battles.py --all                    # full 300-round schedule

Reads:   config/season-01.json, /tmp/schedule.json (or --schedule path),
         competitors/<name>/submission/submission.json
Writes:  results/raw/<battle_id>.json  (one record per battle)

Compile-on-first-use: builds $RUNNER_HOME the first time (or when --rebuild is passed).
"""
from __future__ import annotations

import argparse
import hashlib
import json
import os
import shutil
import subprocess
import sys
import tempfile
from datetime import datetime, timezone
from pathlib import Path
from typing import Any

# ---------------------------------------------------------------------------
# Paths (all relative to repo root, which is cwd when this script is called)
# ---------------------------------------------------------------------------
REPO_ROOT       = Path(__file__).resolve().parents[2]
CONFIG_PATH     = REPO_ROOT / "config" / "season-01.json"
SCHEDULE_PATH   = Path("/tmp/schedule.json")
RESULTS_DIR      = REPO_ROOT / "results" / "season-01"
LOGS_DIR        = REPO_ROOT / "results" / "logs"
BATTLE_RUNNER_SRC = REPO_ROOT / "arena" / "scripts" / "BattleRunner.java"
SHARED_HOME     = Path(os.environ.get("ROBOCODE_HOME", str(Path.home() / "robocode-1.13.0")))
RUNNER_HOME     = Path(os.environ.get("RUNNER_HOME", str(Path.home() / "tournament-runner")))

# Code -> competitor directory name
CODE_TO_DIR: dict[str, str] = {
    "KIL": "kilo",
    "AGY": "antigravity",
    "COD": "codex",
    "COP": "copilot",
}

# Frozen artifact hashes from audit-log — single source of truth
FROZEN_HASHES: dict[str, str] = {
    "KIL": "fff651c0627a68fd554991f284cd4e85bb1b4295f7a207151e5467c95e586322",
    "AGY": "a5fd8f0a8fb1e69f6b0215a0349e2c4b77fdb434bd421ac6fe42f329b52c24cc",
    "COD": "cac554db17763649eb029e80aeb448bb24135f2b29e3443392712c1b2b739329",
    "COP": "0fff03f161acf81391f46fd11aec71c90bcbbd673125388adc1304fec09ebb33",
}

# Engine constants (from M0 verification)
ENGINE_VERSION  = "1.13.0"
ENGINE_SHA256   = "8c5ab5d808c4b71a07f6a9f9a708bf8ea79e43b4f11e3470590b6d6bb5826e01"


# ---------------------------------------------------------------------------
# Helpers
# ---------------------------------------------------------------------------

def _now_utc() -> str:
    return datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")


def _sha256_file(path: Path) -> str:
    h = hashlib.sha256()
    with path.open("rb") as fh:
        for chunk in iter(lambda: fh.read(65536), b""):
            h.update(chunk)
    return h.hexdigest()


def _sha256_submission(submission_dir: Path) -> str:
    """Reproduce the artifact hash: sorted file list, sha256sum of each, sha256sum of that."""
    files = sorted(f for f in submission_dir.rglob("*") if f.is_file())
    inner = hashlib.sha256()
    for f in files:
        digest = _sha256_file(f)
        inner.update(f"{digest}  {f}\n".encode())
    return hashlib.sha256(inner.hexdigest().encode() + b"  -\n").hexdigest()


def _artifact_hash_command(submission_dir: Path) -> str:
    """Run the canonical shell command and return the hash — matches audit-log method."""
    result = subprocess.run(
        ["bash", "-c",
         f"cd {submission_dir} && "
         f"find submission -type f -print0 | sort -z | xargs -0 sha256sum | sha256sum"],
        capture_output=True, text=True, check=True,
    )
    return result.stdout.strip().split()[0]


def verify_hashes(log: list[str]) -> None:
    """Verify all four frozen submission hashes. Raises RuntimeError on mismatch."""
    for code, expected in FROZEN_HASHES.items():
        competitor = CODE_TO_DIR[code]
        sub_dir = REPO_ROOT / "competitors" / competitor
        log.append(f"[hash-check] {code}: computing...")
        actual = _artifact_hash_command(sub_dir)
        if actual != expected:
            raise RuntimeError(
                f"HASH MISMATCH for {code}: expected {expected}, got {actual}"
            )
        log.append(f"[hash-check] {code}: MATCH ({actual[:16]}…)")


def load_submission_meta(code: str) -> dict[str, Any]:
    competitor = CODE_TO_DIR[code]
    path = REPO_ROOT / "competitors" / competitor / "submission" / "submission.json"
    with path.open(encoding="utf-8") as fh:
        return json.load(fh)


# ---------------------------------------------------------------------------
# Runner home setup
# ---------------------------------------------------------------------------

def build_runner_home(log: list[str], force: bool = False) -> Path:
    """Build RUNNER_HOME: copy shared install, compile all four robots into it."""
    if RUNNER_HOME.exists() and not force:
        log.append(f"[runner-home] exists at {RUNNER_HOME}, skipping rebuild")
        return RUNNER_HOME

    log.append(f"[runner-home] building at {RUNNER_HOME}")
    if RUNNER_HOME.exists():
        shutil.rmtree(RUNNER_HOME)

    # 1. Copy the shared Robocode install
    shutil.copytree(str(SHARED_HOME), str(RUNNER_HOME))
    log.append(f"[runner-home] copied from {SHARED_HOME}")

    # 2. Remove stale robot database so engine rescans on first use
    db = RUNNER_HOME / "robots" / "robot.database"
    if db.exists():
        db.unlink()
        log.append("[runner-home] removed stale robot.database")

    # 3. Compile each competitor's frozen source into RUNNER_HOME/robots/<pkg>/
    #    Copy sources to a scratch location first — never compile from competitors/
    with tempfile.TemporaryDirectory(prefix="m2-src-") as scratch:
        scratch_path = Path(scratch)
        for code, competitor in CODE_TO_DIR.items():
            src_dir = REPO_ROOT / "competitors" / competitor / "submission" / "src"
            dst_dir = scratch_path / competitor
            shutil.copytree(str(src_dir), str(dst_dir))

        java_files = list(scratch_path.rglob("*.java"))
        log.append(f"[compile] {len(java_files)} .java files from scratch copy")

        cp = str(RUNNER_HOME / "libs" / "*")
        out_dir = RUNNER_HOME / "robots"
        cmd = (
            ["javac", "-Xlint:all", "-cp", cp, "-d", str(out_dir)]
            + [str(f) for f in sorted(java_files)]
        )
        result = subprocess.run(cmd, capture_output=True, text=True)
        if result.stdout.strip():
            log.append(f"[compile] stdout: {result.stdout.strip()}")
        if result.stderr.strip():
            log.append(f"[compile] stderr: {result.stderr.strip()}")
        if result.returncode != 0:
            raise RuntimeError(
                f"compile failed (exit {result.returncode}): {result.stderr.strip()}"
            )
        log.append(f"[compile] exit 0")

    # 4. Add organizer-supplied .properties files alongside compiled classes
    #    These are NOT part of the frozen submissions (codex is missing one; copilot
    #    has hers at submission root). Log each copy.
    _copy_properties(log)
    _compile_battle_runner(log)

    return RUNNER_HOME


def _copy_properties(log: list[str]) -> None:
    """Copy .properties files into the runner home alongside compiled classes.
    Uses only files from competitors/ (read-only) or work/build/ for codex."""
    copies = [
        # (source, dest_relative_to_RUNNER_HOME/robots/)
        # Robocode expects <ClassName>.properties next to the compiled class.
        ("kilo/submission/src/kilo/robot.properties",
         "kilo/KiloRobot.properties"),
        ("antigravity/submission/src/ag/robo/AegisPrime.properties",
         "ag/robo/AegisPrime.properties"),
        ("codex/work/build/robots/codex/OrbitSentinel.properties",
         "codex/OrbitSentinel.properties"),
        ("copilot/submission/CopilotPulse.properties",
         "CopilotPulse.properties"),
    ]
    for src_rel, dst_rel in copies:
        src = REPO_ROOT / "competitors" / src_rel
        dst = RUNNER_HOME / "robots" / dst_rel
        dst.parent.mkdir(parents=True, exist_ok=True)
        shutil.copy2(str(src), str(dst))
        log.append(f"[properties] copied {src_rel} -> robots/{dst_rel}")


def _compile_battle_runner(log: list[str]) -> None:
    """Compile BattleRunner.java against RUNNER_HOME/libs/ into RUNNER_HOME."""
    cp = str(RUNNER_HOME / "libs" / "*")
    cmd = ["javac", "-cp", cp, "-d", str(RUNNER_HOME), str(BATTLE_RUNNER_SRC)]
    result = subprocess.run(cmd, capture_output=True, text=True)
    if result.stderr.strip():
        log.append(f"[BattleRunner] compile stderr: {result.stderr.strip()}")
    if result.returncode != 0:
        raise RuntimeError(
            f"BattleRunner.java compile failed (exit {result.returncode}): {result.stderr.strip()}"
        )
    log.append("[BattleRunner] compiled OK")


# ---------------------------------------------------------------------------
# Robot spec string
# ---------------------------------------------------------------------------

def robot_spec(code: str) -> str:
    """Return the getLocalRepository filter string for a code, e.g. 'kilo.KiloRobot*'."""
    meta = load_submission_meta(code)
    return meta["robot_class"] + "*"


# ---------------------------------------------------------------------------
# Single battle execution
# ---------------------------------------------------------------------------

def run_one_battle(
    spec: dict[str, Any],
    config: dict[str, Any],
    config_hash: str,
    log: list[str],
    classification_override: str | None = None,
) -> dict[str, Any]:
    """Run one battle round. Returns a battle record dict.

    classification_override: if set (e.g. "test"), stamped into the record's
    classification field, overriding the runner's own classification.
    """
    battle_id = spec["battle_id"]
    r1_code = spec["robot_1"]
    r2_code = spec["robot_2"]
    bw = spec["battlefield"]["width"]
    bh = spec["battlefield"]["height"]

    r1_spec_str = robot_spec(r1_code)
    r2_spec_str = robot_spec(r2_code)

    jdk = subprocess.run(["java", "-version"], capture_output=True, text=True)
    jdk_ver = jdk.stderr.splitlines()[0] if jdk.stderr else "unknown"

    started_at = _now_utc()
    log.append(f"[battle] {battle_id}: {r1_code}({r1_spec_str}) vs {r2_code}({r2_spec_str})")

    # Per-battle turn log: robot states, console output, engine messages
    LOGS_DIR.mkdir(parents=True, exist_ok=True)
    log_path = LOGS_DIR / f"{spec['battle_id']}.log"

    cp = str(RUNNER_HOME / "libs" / "*") + ":" + str(RUNNER_HOME)
    cmd = [
        "java", "-Djava.awt.headless=true",
        "-cp", cp,
        "BattleRunner",
        str(RUNNER_HOME),
        r1_spec_str,
        r2_spec_str,
        str(bw),
        str(bh),
        str(log_path),
    ]

    try:
        result = subprocess.run(cmd, capture_output=True, text=True, timeout=120)
    except subprocess.TimeoutExpired:
        ended_at = _now_utc()
        log.append(f"[battle] {battle_id}: TIMEOUT")
        return _make_record(
            spec, config_hash, jdk_ver,
            {"status": "error", "classification": "infrastructure",
             "failure_detail": "runner timeout after 120 s"},
            started_at, ended_at,
            classification_override=classification_override,
        )

    ended_at = _now_utc()

    if result.returncode == 1:
        stderr = result.stderr.strip()
        log.append(f"[battle] {battle_id}: infrastructure error: {stderr}")
        return _make_record(
            spec, config_hash, jdk_ver,
            {"status": "error", "classification": "infrastructure",
             "failure_detail": stderr or "BattleRunner exited 1"},
            started_at, ended_at,
            classification_override=classification_override,
        )

    stdout = result.stdout.strip()
    try:
        raw = json.loads(stdout)
    except json.JSONDecodeError as exc:
        log.append(f"[battle] {battle_id}: JSON parse error: {exc}\nstdout={stdout!r}")
        return _make_record(
            spec, config_hash, jdk_ver,
            {"status": "error", "classification": "infrastructure",
             "failure_detail": f"JSON parse error: {exc}"},
            started_at, ended_at,
            classification_override=classification_override,
        )

    status = raw.get("status", "error")
    winner_pos = raw.get("winner")

    if winner_pos == "robot_1":
        winner_code = r1_code
    elif winner_pos == "robot_2":
        winner_code = r2_code
    elif winner_pos == "draw":
        winner_code = "draw"
    else:
        winner_code = None

    log.append(
        f"[battle] {battle_id}: status={status} winner={winner_code} "
        f"scores={raw.get('score_r1', 0)}/{raw.get('score_r2', 0)} "
        f"survival={raw.get('survival_r1', 0)}/{raw.get('survival_r2', 0)} "
        f"turns={raw.get('turns', 0)}"
    )
    if raw.get("name_r1") or raw.get("name_r2"):
        log.append(
            f"[battle] {battle_id}: engine names: "
            f"r1={raw.get('name_r1')!r} v{raw.get('version_r1')!r}, "
            f"r2={raw.get('name_r2')!r} v{raw.get('version_r2')!r}"
        )

    return _make_record(
        spec, config_hash, jdk_ver, raw,
        started_at, ended_at,
        winner_code=winner_code,
        classification_override=classification_override,
        log_path=str(log_path),
    )


def _make_record(
    spec: dict[str, Any],
    config_hash: str,
    jdk_ver: str,
    raw: dict[str, Any],
    started_at: str,
    ended_at: str,
    winner_code: str | None = None,
    rerun_of: str | None = None,
    classification_override: str | None = None,
    log_path: str | None = None,
) -> dict[str, Any]:
    r1_code = spec["robot_1"]
    r2_code = spec["robot_2"]
    r1_meta = load_submission_meta(r1_code)
    r2_meta = load_submission_meta(r2_code)

    status = raw.get("status", "error")
    classification = raw.get("classification")
    if classification_override is not None:
        classification = classification_override

    # Round outcome
    if status == "completed" and winner_code is not None:
        if winner_code == r1_code:
            round_winner = r1_code
        elif winner_code == r2_code:
            round_winner = r2_code
        else:
            round_winner = "draw"
    else:
        round_winner = None

    failure_detail = raw.get("failure_detail")
    failure_field = None
    if failure_detail:
        failure_field = {
            "classification": raw.get("classification"),
            "detail": failure_detail,
        }

    # Damage terms, per robot, straight from BattleResults (see Javadoc):
    #   bullet_damage       — "bullet damage score of this robot in the battle"
    #   bullet_damage_bonus — "bullet damage bonus" (kill bonus on top of damage)
    #   ram_damage          — "ram damage score"
    #   ram_damage_bonus    — "ram damage bonus" (kill bonus)
    # damage_dealt = bullet_damage + ram_damage (the two damage scores,
    # excluding the kill bonuses; bonuses recorded separately below).
    damage_r1 = raw.get("bullet_damage_r1", 0) + raw.get("ram_damage_r1", 0)
    damage_r2 = raw.get("bullet_damage_r2", 0) + raw.get("ram_damage_r2", 0)

    # Survival: last turn each robot was observed not DEAD (from TurnEnded
    # snapshots). Falls back to round turn count if snapshots were unavailable.
    survival_r1 = raw.get("survival_r1")
    survival_r2 = raw.get("survival_r2")

    return {
        "battle_id": spec["battle_id"],
        "season": spec["season"],
        "matchup": spec["matchup"],
        "orientation": spec["orientation"],
        "robots": {
            "robot_1": {
                "code": r1_code,
                "class": r1_meta["robot_class"],
                "engine_name": raw.get("name_r1"),
                "engine_version": raw.get("version_r1"),
                "commit_sha": None,
                "artifact_sha256": FROZEN_HASHES.get(r1_code),
            },
            "robot_2": {
                "code": r2_code,
                "class": r2_meta["robot_class"],
                "engine_name": raw.get("name_r2"),
                "engine_version": raw.get("version_r2"),
                "commit_sha": None,
                "artifact_sha256": FROZEN_HASHES.get(r2_code),
            },
        },
        "engine": {
            "name": "Robocode Classic",
            "version": ENGINE_VERSION,
            "sha256": ENGINE_SHA256,
        },
        "jdk_version": jdk_ver,
        "config_sha256": config_hash,
        "rounds": [
            {
                "round": 1,
                "winner": round_winner,
                "official_score": {r1_code: raw.get("score_r1", 0),
                                   r2_code: raw.get("score_r2", 0)},
                "damage_dealt":   {r1_code: damage_r1, r2_code: damage_r2},
                "damage_terms": {
                    r1_code: {
                        "bullet_damage": raw.get("bullet_damage_r1", 0),
                        "bullet_damage_bonus": raw.get("bullet_damage_bonus_r1", 0),
                        "ram_damage": raw.get("ram_damage_r1", 0),
                        "ram_damage_bonus": raw.get("ram_damage_bonus_r1", 0),
                    },
                    r2_code: {
                        "bullet_damage": raw.get("bullet_damage_r2", 0),
                        "bullet_damage_bonus": raw.get("bullet_damage_bonus_r2", 0),
                        "ram_damage": raw.get("ram_damage_r2", 0),
                        "ram_damage_bonus": raw.get("ram_damage_bonus_r2", 0),
                    },
                },
                "survival_time":  {r1_code: survival_r1, r2_code: survival_r2},
                "failure": failure_field,
            }
        ],
        "status": status,
        "classification": classification,
        # Exception counts are NOT measured: robots may catch and discard
        # exceptions silently (e.g. AegisPrime's catch-all run loop), so a
        # zero is not evidence of zero exceptions. The console-based count
        # of stack-trace headers is kept separately.
        "robot_exceptions": None,
        "robot_exceptions_note": "not measured: robots may catch and discard exceptions silently",
        "stack_traces_seen": {
            r1_code: raw.get("stack_traces_r1", 0),
            r2_code: raw.get("stack_traces_r2", 0),
        },
        "log_path": log_path,
        "started_at_utc": started_at,
        "ended_at_utc": ended_at,
        "rerun_of": rerun_of,
    }


# ---------------------------------------------------------------------------
# Void / rerun logic
# ---------------------------------------------------------------------------

def should_rerun(record: dict[str, Any]) -> bool:
    """Return True if the battle should be rerun (infrastructure or missing result)."""
    return record["status"] in ("error",) and record.get("classification") == "infrastructure"


def rerun_id(battle_id: str) -> str:
    return battle_id + "-RERUN1"


# ---------------------------------------------------------------------------
# Schedule loading
# ---------------------------------------------------------------------------

def load_schedule(path: Path) -> list[dict[str, Any]]:
    with path.open(encoding="utf-8") as fh:
        data = json.load(fh)
    return data["battles"]


# ---------------------------------------------------------------------------
# Main entry point
# ---------------------------------------------------------------------------

def run(
    battle_ids: list[str] | None,
    all_battles: bool,
    schedule_path: Path,
    rebuild: bool,
    log: list[str] | None = None,
    classification: str | None = None,
) -> list[dict[str, Any]]:
    """Core runner logic. Returns list of written records."""
    if log is None:
        log = []

    config_hash = _sha256_file(CONFIG_PATH)
    with CONFIG_PATH.open(encoding="utf-8") as fh:
        config = json.load(fh)

    # Hash verification — mandatory before any battle
    verify_hashes(log)

    # Build runner home if needed
    build_runner_home(log, force=rebuild)

    # Load schedule
    schedule = load_schedule(schedule_path)
    schedule_index = {b["battle_id"]: b for b in schedule}

    # Choose which battles to run
    if all_battles:
        to_run = schedule
    elif battle_ids:
        missing = [bid for bid in battle_ids if bid not in schedule_index]
        if missing:
            raise ValueError(f"battle IDs not in schedule: {missing}")
        to_run = [schedule_index[bid] for bid in battle_ids]
    else:
        raise ValueError("specify --battle <id> or --all")

    RESULTS_DIR.mkdir(parents=True, exist_ok=True)
    records = []

    for spec in to_run:
        bid = spec["battle_id"]
        out_path = RESULTS_DIR / f"{bid}.json"

        record = run_one_battle(spec, config, config_hash, log,
                                classification_override=classification)

        # Void and rerun once on infrastructure failure
        if should_rerun(record):
            # Save original as void
            record["status"] = "void"
            out_path.write_text(json.dumps(record, indent=2) + "\n", encoding="utf-8")
            log.append(f"[rerun] {bid} voided; attempting rerun as {rerun_id(bid)}")

            # Rerun
            rerun_spec = dict(spec)
            rerun_spec["battle_id"] = rerun_id(bid)
            rerun_record = run_one_battle(rerun_spec, config, config_hash, log,
                                          classification_override=classification)
            rerun_record["rerun_of"] = bid
            rerun_path = RESULTS_DIR / f"{rerun_id(bid)}.json"
            rerun_path.write_text(json.dumps(rerun_record, indent=2) + "\n", encoding="utf-8")
            log.append(f"[rerun] wrote {rerun_path}")
            records.append(rerun_record)
        else:
            out_path.write_text(json.dumps(record, indent=2) + "\n", encoding="utf-8")
            records.append(record)

    return records


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="M2 tournament runner")
    group = parser.add_mutually_exclusive_group(required=True)
    group.add_argument("--battle", metavar="ID", help="run a single battle by ID")
    group.add_argument("--all", action="store_true", help="run all 300 scheduled battles")
    parser.add_argument(
        "--schedule", type=Path, default=SCHEDULE_PATH,
        help=f"path to schedule JSON (default: {SCHEDULE_PATH})",
    )
    parser.add_argument("--rebuild", action="store_true", help="force rebuild of runner home")
    parser.add_argument(
        "--classification", metavar="LABEL", default=None,
        help="stamp a classification label (e.g. 'test') into the written records",
    )
    args = parser.parse_args(argv)

    log: list[str] = []
    try:
        battle_ids = [args.battle] if args.battle else None
        records = run(
            battle_ids=battle_ids,
            all_battles=args.all,
            schedule_path=args.schedule,
            rebuild=args.rebuild,
            log=log,
            classification=args.classification,
        )
    except Exception as exc:
        for line in log:
            print(line, file=sys.stderr)
        print(f"FATAL: {exc}", file=sys.stderr)
        return 2
    finally:
        for line in log:
            print(line)

    for record in records:
        print(f"  wrote {record['battle_id']}: status={record['status']} "
              f"winner={record['rounds'][0]['winner'] if record['rounds'] else '?'}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
