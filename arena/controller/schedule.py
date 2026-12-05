"""Build the Season round-robin battle schedule from the season configuration.

Standard library only. This module does not run battles; it only produces the
list of battle specifications that a future runner (milestone M2) will execute.

Usage:
    python3 arena/controller/schedule.py --config config/season-01.json --out results/schedule.json
"""
from __future__ import annotations

import argparse
import itertools
import json
import sys
from pathlib import Path
from typing import Any

EXPECTED_ORIENTATIONS = ("A", "B")


class ConfigError(ValueError):
    """Raised when the season configuration is inconsistent."""


def load_config(path: Path) -> dict[str, Any]:
    with path.open("r", encoding="utf-8") as fh:
        config = json.load(fh)
    validate_config(config)
    return config


def validate_config(config: dict[str, Any]) -> None:
    """Check the fields the schedule depends on. Raises ConfigError on failure."""
    try:
        participants = config["participants"]
        fmt = config["format"]
        codes = [p["code"] for p in participants]
        battlefield = fmt["battlefield"]
        rounds = fmt["rounds_per_orientation"]
        orientations = fmt["orientations_per_matchup"]
        robots = fmt["robots_per_battle"]
    except (KeyError, TypeError) as exc:
        raise ConfigError(f"missing or malformed configuration field: {exc}") from exc

    if fmt.get("type") != "round-robin":
        raise ConfigError("format.type must be 'round-robin'")
    if len(codes) < 2:
        raise ConfigError("at least two participants are required")
    if len(set(codes)) != len(codes):
        raise ConfigError("participant codes must be unique")
    for code in codes:
        if not (isinstance(code, str) and len(code) == 3 and code.isupper() and code.isalpha()):
            raise ConfigError(f"participant code must be three upper-case letters: {code!r}")
    if robots != 2:
        raise ConfigError("Robocode battles in this season use exactly two robots")
    if orientations != len(EXPECTED_ORIENTATIONS):
        raise ConfigError("orientations_per_matchup must be 2 (orientations A and B)")
    if not (isinstance(rounds, int) and rounds > 0):
        raise ConfigError("rounds_per_orientation must be a positive integer")
    if not (isinstance(battlefield.get("width"), int) and isinstance(battlefield.get("height"), int)):
        raise ConfigError("battlefield width and height must be integers")
    if rounds > 99:
        raise ConfigError("rounds_per_orientation must be at most 99 to keep round IDs two digits")


def build_schedule(config: dict[str, Any]) -> list[dict[str, Any]]:
    """Return one battle specification per round, in deterministic order."""
    validate_config(config)
    participants = config["participants"]
    codes = [p["code"] for p in participants]
    battlefield = config["format"]["battlefield"]
    rounds = config["format"]["rounds_per_orientation"]
    season = config["season"]

    battles: list[dict[str, Any]] = []
    matchups = itertools.combinations(codes, 2)
    for index, (first, second) in enumerate(matchups, start=1):
        matchup_code = f"M{index}"
        for orientation in EXPECTED_ORIENTATIONS:
            robot_1, robot_2 = (first, second) if orientation == "A" else (second, first)
            for round_number in range(1, rounds + 1):
                battles.append({
                    "battle_id": f"S{season}-{matchup_code}-{orientation}-R{round_number:02d}",
                    "season": season,
                    "matchup": matchup_code,
                    "participants": [first, second],
                    "orientation": orientation,
                    "round": round_number,
                    "robot_1": robot_1,
                    "robot_2": robot_2,
                    "battlefield": {"width": battlefield["width"], "height": battlefield["height"]},
                    "seed": None,
                })
    return battles


def expected_round_count(config: dict[str, Any]) -> int:
    """Number of rounds the format implies: pairs x orientations x rounds."""
    n = len(config["participants"])
    pairs = n * (n - 1) // 2
    return pairs * config["format"]["orientations_per_matchup"] * config["format"]["rounds_per_orientation"]


def verify_schedule(battles: list[dict[str, Any]], config: dict[str, Any]) -> None:
    """Raise ConfigError if the schedule does not match the format."""
    expected = expected_round_count(config)
    if len(battles) != expected:
        raise ConfigError(f"schedule has {len(battles)} rounds, expected {expected}")
    ids = [b["battle_id"] for b in battles]
    if len(set(ids)) != len(ids):
        raise ConfigError("battle IDs are not unique")
    for battle in battles:
        if battle["robot_1"] == battle["robot_2"]:
            raise ConfigError(f"{battle['battle_id']} pairs a participant with itself")
        if {battle["robot_1"], battle["robot_2"]} != set(battle["participants"]):
            raise ConfigError(f"{battle['battle_id']} robots do not match its matchup")


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="Generate the Season round-robin schedule.")
    parser.add_argument("--config", type=Path, required=True, help="path to season configuration JSON")
    parser.add_argument("--out", type=Path, help="write schedule JSON to this path (default: stdout)")
    args = parser.parse_args(argv)

    try:
        config = load_config(args.config)
        battles = build_schedule(config)
        verify_schedule(battles, config)
    except (OSError, json.JSONDecodeError, ConfigError) as exc:
        print(f"error: {exc}", file=sys.stderr)
        return 2

    payload = {"season": config["season"], "round_count": len(battles), "battles": battles}
    text = json.dumps(payload, indent=2) + "\n"
    if args.out:
        args.out.parent.mkdir(parents=True, exist_ok=True)
        args.out.write_text(text, encoding="utf-8")
        print(f"wrote {len(battles)} battle specs to {args.out}")
    else:
        sys.stdout.write(text)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
