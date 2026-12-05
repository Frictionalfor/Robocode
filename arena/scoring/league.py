"""League scoring for the Season: matchup outcomes, league points, and ranking.

Rules are defined in docs/SCORING.md. Standard library only.

Input: battle records (see templates/battle-record.json). Only records with
status "completed" are scored. Records with status "void" or "not_run" are
excluded, and a matchup that does not have its full number of rounds is marked
"incomplete" and is not awarded league points.

Usage:
    python3 arena/scoring/league.py --config config/season-01.json \
        --records results/raw --out results/standings.json
"""
from __future__ import annotations

import argparse
import csv
import json
import sys
from collections import defaultdict
from pathlib import Path
from typing import Any, Iterable

ROUNDS_PER_MATCHUP_DEFAULT = 50  # 2 orientations x 25 rounds


def _points(config: dict[str, Any]) -> dict[str, int]:
    pts = config["league_points"]
    return {"win": pts["win"], "draw": pts["draw"], "loss": pts["loss"]}


def load_battle_records(directory: Path) -> list[dict[str, Any]]:
    records = []
    for path in sorted(directory.glob("*.json")):
        with path.open("r", encoding="utf-8") as fh:
            records.append(json.load(fh))
    return records


def _pair_key(a: str, b: str) -> tuple[str, str]:
    return (a, b) if a < b else (b, a)


def compute_standings(
    battles: Iterable[dict[str, Any]],
    config: dict[str, Any],
    rounds_per_matchup: int = ROUNDS_PER_MATCHUP_DEFAULT,
) -> dict[str, Any]:
    """Return standings and matchup outcomes. Pure function: no I/O."""
    codes = [p["code"] for p in config["participants"]]
    names = {p["code"]: p["name"] for p in config["participants"]}
    points = _points(config)

    # Per matchup: round wins per participant and drawn rounds.
    round_wins: dict[tuple[str, str], dict[str, int]] = defaultdict(lambda: defaultdict(int))
    round_draws: dict[tuple[str, str], int] = defaultdict(int)
    rounds_seen: dict[tuple[str, str], int] = defaultdict(int)
    official: dict[str, float] = defaultdict(float)
    damage: dict[str, float] = defaultdict(float)
    survival: dict[str, list[float]] = defaultdict(list)

    for battle in battles:
        if battle.get("status") != "completed":
            continue
        robots = [battle["robots"]["robot_1"]["code"], battle["robots"]["robot_2"]["code"]]
        key = _pair_key(*robots)
        for rnd in battle.get("rounds", []):
            rounds_seen[key] += 1
            winner = rnd.get("winner")
            if winner == "draw":
                round_draws[key] += 1
            elif winner in robots:
                round_wins[key][winner] += 1
            else:
                raise ValueError(f"{battle.get('battle_id')}: invalid round winner {winner!r}")
            for code in robots:
                score = (rnd.get("official_score") or {}).get(code)
                if score is not None:
                    official[code] += float(score)
                dealt = (rnd.get("damage_dealt") or {}).get(code)
                if dealt is not None:
                    damage[code] += float(dealt)
                alive = (rnd.get("survival_time") or {}).get(code)
                if alive is not None:
                    survival[code].append(float(alive))

    matchups = []
    league: dict[str, dict[str, Any]] = {c: {
        "code": c, "name": names[c], "matchups_won": 0, "matchups_drawn": 0, "matchups_lost": 0,
        "league_points": 0, "rounds_won": 0, "rounds_drawn": 0, "rounds_lost": 0,
    } for c in codes}
    head_to_head: dict[str, dict[str, int]] = {c: {o: 0 for o in codes if o != c} for c in codes}

    for a_idx, a in enumerate(codes):
        for b in codes[a_idx + 1:]:
            key = _pair_key(a, b)
            seen = rounds_seen.get(key, 0)
            wins_a = round_wins[key].get(a, 0)
            wins_b = round_wins[key].get(b, 0)
            draws = round_draws.get(key, 0)
            complete = seen == rounds_per_matchup
            if not complete:
                outcome = "incomplete"
                pts_a = pts_b = 0
            elif wins_a > wins_b:
                outcome, pts_a, pts_b = "win_a", points["win"], points["loss"]
            elif wins_b > wins_a:
                outcome, pts_a, pts_b = "win_b", points["loss"], points["win"]
            else:
                outcome, pts_a, pts_b = "draw", points["draw"], points["draw"]

            matchups.append({
                "matchup": f"{a}-{b}", "rounds": seen, "complete": complete,
                "rounds_won": {a: wins_a, b: wins_b}, "rounds_drawn": draws, "outcome": outcome,
                "league_points": {a: pts_a, b: pts_b},
            })
            if not complete:
                continue
            head_to_head[a][b] = pts_a
            head_to_head[b][a] = pts_b
            for code, won, pts in ((a, wins_a, pts_a), (b, wins_b, pts_b)):
                league[code]["league_points"] += pts
                league[code]["rounds_won"] += won
                league[code]["rounds_lost"] += (wins_b if code == a else wins_a)
                league[code]["rounds_drawn"] += draws
                if pts == points["win"]:
                    league[code]["matchups_won"] += 1
                elif pts == points["draw"]:
                    league[code]["matchups_drawn"] += 1
                else:
                    league[code]["matchups_lost"] += 1

    for c in codes:
        row = league[c]
        row["official_score"] = round(official[c], 4)
        row["damage_dealt"] = round(damage[c], 4)
        row["average_survival_time"] = round(sum(survival[c]) / len(survival[c]), 4) if survival[c] else 0.0

    ordered = _rank(list(league.values()), head_to_head)
    return {"standings": ordered, "matchups": matchups, "head_to_head": head_to_head}


def _rank(rows: list[dict[str, Any]], head_to_head: dict[str, dict[str, int]]) -> list[dict[str, Any]]:
    """Order by league points, then tie-breakers; equal keys share a place (1, 1, 3)."""
    by_points: dict[int, list[dict[str, Any]]] = defaultdict(list)
    for row in rows:
        by_points[row["league_points"]].append(row)

    result: list[dict[str, Any]] = []
    place = 1
    for pts in sorted(by_points, reverse=True):
        group = by_points[pts]
        # Head-to-head league points only count among participants still tied.
        group_codes = [r["code"] for r in group]
        for row in group:
            row["head_to_head_points"] = sum(head_to_head[row["code"]].get(o, 0) for o in group_codes if o != row["code"])
        group.sort(key=lambda r: (
            -r["head_to_head_points"],
            -r["official_score"],
            -r["damage_dealt"],
            -r["rounds_won"],
            -r["average_survival_time"],
        ))
        previous_key = None
        for index, row in enumerate(group):
            key = (row["head_to_head_points"], row["official_score"], row["damage_dealt"],
                   row["rounds_won"], row["average_survival_time"])
            if key != previous_key:
                place = len(result) + 1
            row["place"] = place
            previous_key = key
            result.append(row)
    return result


def write_csv(standings: list[dict[str, Any]], path: Path) -> None:
    fields = ["place", "code", "name", "matchups_won", "matchups_drawn", "matchups_lost",
              "league_points", "rounds_won", "rounds_drawn", "rounds_lost",
              "official_score", "damage_dealt", "average_survival_time", "head_to_head_points"]
    with path.open("w", encoding="utf-8", newline="") as fh:
        writer = csv.DictWriter(fh, fieldnames=fields, extrasaction="ignore")
        writer.writeheader()
        writer.writerows(standings)


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="Compute Season standings from battle records.")
    parser.add_argument("--config", type=Path, required=True)
    parser.add_argument("--records", type=Path, required=True, help="directory of battle record JSON files")
    parser.add_argument("--out", type=Path, required=True, help="output standings JSON path")
    args = parser.parse_args(argv)

    try:
        with args.config.open("r", encoding="utf-8") as fh:
            config = json.load(fh)
        battles = load_battle_records(args.records)
        rounds_per_matchup = 2 * config["format"]["rounds_per_orientation"]
        result = compute_standings(battles, config, rounds_per_matchup)
    except (OSError, json.JSONDecodeError, KeyError, ValueError) as exc:
        print(f"error: {exc}", file=sys.stderr)
        return 2

    args.out.parent.mkdir(parents=True, exist_ok=True)
    args.out.write_text(json.dumps(result, indent=2) + "\n", encoding="utf-8")
    write_csv(result["standings"], args.out.with_suffix(".csv"))
    print(f"wrote standings for {len(result['standings'])} participants to {args.out}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
