"""Unit tests for gauntlet scoreboard parsing and battle launcher helpers."""
from __future__ import annotations

import unittest
from pathlib import Path

from scripts.launch_battle import build_battle_content, discover_fighters, discover_presets
from scripts.run_gauntlet import parse_results_text


SAMPLE_RESULTS = """Results for 10 rounds
Robot Name\t    Total Score    \tSurvival\tSurv Bonus\tBullet Dmg\tBullet Bonus\tRam Dmg * 2\tRam Bonus\t 1sts \t 2nds \t 3rds \t
1st: army.duel.ChronoMatcher*\t5052 (66%)\t3750\t270\t970\t59\t2\t0\t7\t2\t1\t
2nd: ag.robo.AegisPrime*\t2600 (34%)\t1250\t0\t1200\t50\t100\t0\t3\t7\t0\t
"""


class TestArmyTools(unittest.TestCase):
    def test_parse_results_text(self) -> None:
        rows = parse_results_text(SAMPLE_RESULTS)
        self.assertEqual(len(rows), 2)
        self.assertEqual(rows[0]["rank"], 1)
        self.assertEqual(rows[0]["robot"], "army.duel.ChronoMatcher*")
        self.assertEqual(rows[0]["total_score"], 5052)
        self.assertEqual(rows[0]["firsts"], 7)
        self.assertEqual(rows[1]["rank"], 2)
        self.assertEqual(rows[1]["bullet_dmg"], 1200)

    def test_build_battle_content(self) -> None:
        txt = build_battle_content(["army.boss.BigBull*", "army.boss.HunterPack*"], 5, 1200, 900)
        self.assertIn("robocode.battle.numRounds=5", txt)
        self.assertIn("robocode.battleField.width=1200", txt)
        self.assertIn("robocode.battle.selectedRobots=army.boss.BigBull*,army.boss.HunterPack*", txt)

    def test_discover_presets_and_fighters(self) -> None:
        presets = [p.stem for p in discover_presets()]
        self.assertIn("champions_gauntlet", presets)
        fighters = discover_fighters()
        self.assertTrue(any(f.startswith("army.boss.BigBull") for f in fighters))


if __name__ == "__main__":
    unittest.main()
