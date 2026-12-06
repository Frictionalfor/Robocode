import json
import unittest
from pathlib import Path

from arena.controller.schedule import build_schedule
from arena.scoring.league import compute_standings

CONFIG_PATH = Path(__file__).resolve().parents[2] / "config" / "season-01.json"


def load_config():
    with CONFIG_PATH.open(encoding="utf-8") as fh:
        return json.load(fh)


def make_records(config, winner_for_battle, status="completed", skip=None):
    """Build battle records from the schedule. winner_for_battle(spec) -> code or 'draw'."""
    records = {}
    for spec in build_schedule(config):
        if skip and skip(spec):
            continue
        key = spec["battle_id"]
        winner = winner_for_battle(spec)
        records.setdefault(key, {
            "battle_id": key,
            "matchup": spec["matchup"],
            "status": status,
            "robots": {
                "robot_1": {"code": spec["robot_1"]},
                "robot_2": {"code": spec["robot_2"]},
            },
            "rounds": [],
        })
        records[key]["rounds"].append({
            "round": spec["round"],
            "winner": winner,
            "official_score": {spec["robot_1"]: 10, spec["robot_2"]: 5},
            "damage_dealt": {spec["robot_1"]: 20, spec["robot_2"]: 10},
            "survival_time": {spec["robot_1"]: 100, spec["robot_2"]: 80},
        })
    return list(records.values())


def stronger_wins(config):
    """Lower index in participant list always wins the round."""
    order = {p["code"]: i for i, p in enumerate(config["participants"])}
    return lambda spec: min(spec["participants"], key=lambda c: order[c])


class LeagueTests(unittest.TestCase):
    def setUp(self):
        self.config = load_config()
        self.rounds_per_matchup = 2 * self.config["format"]["rounds_per_orientation"]

    def standings(self, records):
        return compute_standings(records, self.config, self.rounds_per_matchup)

    def test_strongest_ordering_gives_expected_points(self):
        records = make_records(self.config, stronger_wins(self.config))
        result = self.standings(records)
        order = [(r["code"], r["league_points"], r["place"]) for r in result["standings"]]
        self.assertEqual(order, [("KIL", 9, 1), ("AGY", 6, 2), ("COD", 3, 3), ("COP", 0, 4)])

    def test_matchup_points_are_3_for_win_and_0_for_loss(self):
        result = self.standings(make_records(self.config, stronger_wins(self.config)))
        for m in result["matchups"]:
            self.assertTrue(m["complete"])
            self.assertIn(m["outcome"], ("win_a", "win_b"))
            self.assertEqual(sorted(m["league_points"].values()), [0, 3])

    def test_all_draws_give_one_point_each(self):
        records = make_records(self.config, lambda spec: "draw")
        result = self.standings(records)
        self.assertTrue(all(r["league_points"] == 3 for r in result["standings"]))
        self.assertTrue(all(r["place"] == 1 for r in result["standings"]))

    def test_voided_battles_are_excluded_and_matchup_is_incomplete(self):
        records = make_records(
            self.config,
            stronger_wins(self.config),
            skip=lambda spec: spec["matchup"] == "M1" and spec["orientation"] == "A",
        )
        result = self.standings(records)
        m1 = next(m for m in result["matchups"] if m["matchup"] == "KIL-AGY")
        self.assertFalse(m1["complete"])
        self.assertEqual(m1["outcome"], "incomplete")
        kil = next(r for r in result["standings"] if r["code"] == "KIL")
        self.assertEqual(kil["league_points"], 6)  # M1 not awarded

    def test_void_status_records_are_ignored(self):
        records = make_records(self.config, stronger_wins(self.config), status="void")
        result = self.standings(records)
        self.assertTrue(all(r["league_points"] == 0 for r in result["standings"]))

    def test_head_to_head_breaks_tie(self):
        # Direct test of the tie-break ordering: equal points, head-to-head decides first.
        from arena.scoring.league import _rank

        def row(code, official):
            return {"code": code, "league_points": 3, "official_score": official,
                    "damage_dealt": 0, "rounds_won": 0, "average_survival_time": 0}

        rows = [row("KIL", 999), row("COD", 1)]
        h2h = {"KIL": {"COD": 0}, "COD": {"KIL": 3}}
        ranked = _rank(rows, h2h)
        self.assertEqual([r["code"] for r in ranked], ["COD", "KIL"])

    def test_official_score_breaks_tie_when_head_to_head_is_level(self):
        from arena.scoring.league import _rank

        def row(code, official):
            return {"code": code, "league_points": 1, "official_score": official,
                    "damage_dealt": 0, "rounds_won": 0, "average_survival_time": 0}

        rows = [row("KIL", 10), row("COD", 50)]
        h2h = {"KIL": {"COD": 1}, "COD": {"KIL": 1}}
        ranked = _rank(rows, h2h)
        self.assertEqual([r["code"] for r in ranked], ["COD", "KIL"])
        self.assertEqual([r["place"] for r in ranked], [1, 2])

    def test_tied_participants_share_place(self):
        records = make_records(self.config, lambda spec: "draw")
        places = [r["place"] for r in self.standings(records)["standings"]]
        self.assertEqual(places, [1, 1, 1, 1])

    def test_invalid_winner_is_rejected(self):
        records = make_records(self.config, lambda spec: "NOBODY")
        with self.assertRaises(ValueError):
            self.standings(records)

    def test_total_points_equal_matchup_points(self):
        records = make_records(self.config, stronger_wins(self.config))
        result = self.standings(records)
        total = sum(r["league_points"] for r in result["standings"])
        expected = sum(sum(m["league_points"].values()) for m in result["matchups"])
        self.assertEqual(total, expected)
        self.assertEqual(total, 18)  # 6 matchups, each 3 + 0


if __name__ == "__main__":
    unittest.main()


class OfficialRunTests(unittest.TestCase):
    def test_official_run_records(self):
        repo = Path(__file__).resolve().parents[2]
        rec_dir = repo / "results" / "season-01"
        records = [json.loads(p.read_text()) for p in rec_dir.glob("S01-*.json")]
        self.assertEqual(len(records), 300)
        matchups = set(r["matchup"] for r in records)
        self.assertEqual(len(matchups), 6)
        for m in matchups:
            mrecs = [r for r in records if r["matchup"] == m]
            self.assertEqual(len(mrecs), 50)
        self.assertTrue(all(len(r["rounds"]) == 1 for r in records))
        cfg = json.loads((repo/"config"/"season-01.json").read_text())
        from arena.scoring.league import compute_standings
        result = compute_standings(records, cfg, 50)
        self.assertEqual(len(result["standings"]), 4)
