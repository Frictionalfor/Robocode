import json
import unittest
from pathlib import Path

from arena.controller.schedule import (
    ConfigError,
    build_schedule,
    expected_round_count,
    validate_config,
    verify_schedule,
)

CONFIG_PATH = Path(__file__).resolve().parents[2] / "config" / "season-01.json"


def load():
    with CONFIG_PATH.open(encoding="utf-8") as fh:
        return json.load(fh)


class ScheduleTests(unittest.TestCase):
    def test_season_config_is_valid(self):
        validate_config(load())

    def test_300_rounds_for_four_participants(self):
        config = load()
        self.assertEqual(expected_round_count(config), 300)
        battles = build_schedule(config)
        self.assertEqual(len(battles), 300)
        verify_schedule(battles, config)

    def test_battle_ids_unique_and_formatted(self):
        battles = build_schedule(load())
        ids = [b["battle_id"] for b in battles]
        self.assertEqual(len(set(ids)), 300)
        self.assertIn("S01-M1-A-R01", ids)
        self.assertIn("S01-M6-B-R25", ids)

    def test_six_matchups_in_documented_order(self):
        battles = build_schedule(load())
        pairs = {}
        for b in battles:
            pairs.setdefault(b["matchup"], set(b["participants"]))
        self.assertEqual(pairs["M1"], {"KIL", "AGY"})
        self.assertEqual(pairs["M2"], {"KIL", "COD"})
        self.assertEqual(pairs["M3"], {"KIL", "COP"})
        self.assertEqual(pairs["M4"], {"AGY", "COD"})
        self.assertEqual(pairs["M5"], {"AGY", "COP"})
        self.assertEqual(pairs["M6"], {"COD", "COP"})

    def test_orientation_swaps_robots_and_each_orientation_has_25_rounds(self):
        battles = build_schedule(load())
        for matchup in ("M1", "M6"):
            a = [b for b in battles if b["matchup"] == matchup and b["orientation"] == "A"]
            bb = [b for b in battles if b["matchup"] == matchup and b["orientation"] == "B"]
            self.assertEqual(len(a), 25)
            self.assertEqual(len(bb), 25)
            self.assertEqual(a[0]["robot_1"], bb[0]["robot_2"])
            self.assertEqual(a[0]["robot_2"], bb[0]["robot_1"])

    def test_round_numbers_are_sequential(self):
        battles = build_schedule(load())
        for matchup in ("M1", "M3"):
            for orient in ("A", "B"):
                rounds = [b["round"] for b in battles if b["matchup"] == matchup and b["orientation"] == orient]
                self.assertEqual(rounds, list(range(1, 26)))

    def test_seed_is_not_claimed(self):
        self.assertTrue(all(b["seed"] is None for b in build_schedule(load())))

    def test_rejects_duplicate_codes(self):
        config = load()
        config["participants"][1]["code"] = config["participants"][0]["code"]
        with self.assertRaises(ConfigError):
            validate_config(config)

    def test_rejects_wrong_format(self):
        config = load()
        config["format"]["type"] = "knockout"
        with self.assertRaises(ConfigError):
            validate_config(config)

    def test_rejects_missing_field(self):
        config = load()
        del config["format"]["battlefield"]
        with self.assertRaises(ConfigError):
            validate_config(config)


if __name__ == "__main__":
    unittest.main()
