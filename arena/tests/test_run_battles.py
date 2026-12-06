"""Unit tests for arena/controller/run_battles.py.

The engine is fully mocked: no Robocode, no Java, no network required.
"""
from __future__ import annotations

import json
import os
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path
from unittest.mock import MagicMock, patch

# Make sure we can import the module under test
sys.path.insert(0, str(Path(__file__).resolve().parents[2]))

import arena.controller.run_battles as rb


# ---------------------------------------------------------------------------
# Minimal helpers used in several tests
# ---------------------------------------------------------------------------

FAKE_SCHEDULE = {
    "season": "01",
    "round_count": 2,
    "battles": [
        {
            "battle_id": "S01-M1-A-R01",
            "season": "01",
            "matchup": "M1",
            "participants": ["KIL", "AGY"],
            "orientation": "A",
            "round": 1,
            "robot_1": "KIL",
            "robot_2": "AGY",
            "battlefield": {"width": 800, "height": 600},
            "seed": None,
        },
        {
            "battle_id": "S01-M2-A-R01",
            "season": "01",
            "matchup": "M2",
            "participants": ["KIL", "COD"],
            "orientation": "A",
            "round": 1,
            "robot_1": "KIL",
            "robot_2": "COD",
            "battlefield": {"width": 800, "height": 600},
            "seed": None,
        },
    ],
}

GOOD_RAW = {
    "status": "completed",
    "classification": None,
    "winner": "robot_1",
    "name_r1": "kilo.KiloRobot",
    "version_r1": None,
    "class_r1": "kilo.KiloRobot",
    "name_r2": "ag.robo.AegisPrime",
    "version_r2": "1.0",
    "class_r2": "ag.robo.AegisPrime",
    "score_r1": 500,
    "score_r2": 200,
    "bullet_damage_r1": 120,
    "bullet_damage_r2": 20,
    "bullet_damage_bonus_r1": 30,
    "bullet_damage_bonus_r2": 0,
    "ram_damage_r1": 10,
    "ram_damage_r2": 5,
    "ram_damage_bonus_r1": 0,
    "ram_damage_bonus_r2": 0,
    "survival_r1": 350,
    "survival_r2": 240,
    "turns": 350,
    "failure_detail": None,
}

GOOD_JAVA_OUTPUT = json.dumps(GOOD_RAW)

INFRA_ERROR_OUTPUT = json.dumps({
    "status": "error",
    "classification": "infrastructure",
    "winner": None,
    "score_r1": 0,
    "score_r2": 0,
    "turns": 0,
    "failure_detail": "engine init failed",
})

ROBOT_LOAD_FAIL_OUTPUT = json.dumps({
    "status": "robot_failed_to_load",
    "classification": "robot",
    "winner": None,
    "score_r1": 0,
    "score_r2": 0,
    "turns": 0,
    "failure_detail": "could not load robots",
})


def _fake_submission_meta(code: str) -> dict:
    mapping = {
        "KIL": {"robot_class": "kilo.KiloRobot", "code": "KIL"},
        "AGY": {"robot_class": "ag.robo.AegisPrime", "code": "AGY"},
        "COD": {"robot_class": "codex.OrbitSentinel", "code": "COD"},
        "COP": {"robot_class": "CopilotPulse", "code": "COP"},
    }
    return mapping[code]


def _make_process(stdout: str = GOOD_JAVA_OUTPUT, returncode: int = 0,
                  stderr: str = "") -> MagicMock:
    p = MagicMock()
    p.stdout = stdout
    p.returncode = returncode
    p.stderr = stderr
    return p


# ---------------------------------------------------------------------------
# Tests for _make_record
# ---------------------------------------------------------------------------

class TestMakeRecord(unittest.TestCase):
    def setUp(self):
        self.spec = FAKE_SCHEDULE["battles"][0]
        self.patcher = patch.object(rb, "load_submission_meta", side_effect=_fake_submission_meta)
        self.patcher.start()

    def tearDown(self):
        self.patcher.stop()

    def _make(self, raw, winner_code="KIL", **kw):
        return rb._make_record(
            self.spec, "cfg_hash", "openjdk 21",
            dict(GOOD_RAW, **raw),
            "2026-12-06T00:00:00Z", "2026-12-06T00:00:05Z",
            winner_code=winner_code, **kw,
        )

    def test_completed_winner_robot_1(self):
        record = self._make({})
        self.assertEqual(record["status"], "completed")
        self.assertEqual(record["rounds"][0]["winner"], "KIL")
        self.assertEqual(record["rounds"][0]["official_score"]["KIL"], 500)
        self.assertEqual(record["rounds"][0]["official_score"]["AGY"], 200)
        self.assertIsNone(record["rerun_of"])

    def test_completed_draw(self):
        record = self._make({}, winner_code="draw")
        self.assertEqual(record["rounds"][0]["winner"], "draw")

    def test_error_has_failure_field(self):
        record = self._make({
            "status": "error", "classification": "infrastructure",
            "winner": None, "failure_detail": "engine crash",
        }, winner_code=None)
        self.assertEqual(record["status"], "error")
        self.assertIsNotNone(record["rounds"][0]["failure"])
        self.assertEqual(record["rounds"][0]["failure"]["classification"], "infrastructure")
        self.assertEqual(record["rounds"][0]["failure"]["detail"], "engine crash")

    def test_robot_failed_to_load(self):
        record = self._make({
            "status": "robot_failed_to_load", "classification": "robot",
            "winner": None, "failure_detail": "could not load robots",
        }, winner_code=None)
        self.assertEqual(record["status"], "robot_failed_to_load")
        self.assertEqual(record["classification"], "robot")

    def test_artifact_hashes_recorded(self):
        record = self._make({})
        self.assertEqual(
            record["robots"]["robot_1"]["artifact_sha256"],
            rb.FROZEN_HASHES["KIL"],
        )
        self.assertEqual(
            record["robots"]["robot_2"]["artifact_sha256"],
            rb.FROZEN_HASHES["AGY"],
        )

    def test_rerun_of_field(self):
        record = self._make({}, rerun_of="S01-M1-A-R01")
        self.assertEqual(record["rerun_of"], "S01-M1-A-R01")

    def test_config_hash_recorded(self):
        record = rb._make_record(
            self.spec, "DEADBEEF", "openjdk 21", dict(GOOD_RAW),
            "2026-12-06T00:00:00Z", "2026-12-06T00:00:05Z",
            winner_code="KIL",
        )
        self.assertEqual(record["config_sha256"], "DEADBEEF")

    def test_classification_override(self):
        record = self._make({}, classification_override="test")
        self.assertEqual(record["classification"], "test")

    def test_damage_dealt_excludes_kill_bonuses(self):
        # bullet 120 + ram 10 = 130 for KIL; bonuses (30, 0) excluded
        record = self._make({})
        self.assertEqual(record["rounds"][0]["damage_dealt"]["KIL"], 130)
        self.assertEqual(record["rounds"][0]["damage_dealt"]["AGY"], 25)

    def test_damage_terms_recorded_separately(self):
        record = self._make({})
        terms = record["rounds"][0]["damage_terms"]["KIL"]
        self.assertEqual(terms["bullet_damage"], 120)
        self.assertEqual(terms["bullet_damage_bonus"], 30)
        self.assertEqual(terms["ram_damage"], 10)
        self.assertEqual(terms["ram_damage_bonus"], 0)

    def test_survival_per_robot(self):
        record = self._make({})
        self.assertEqual(record["rounds"][0]["survival_time"]["KIL"], 350)
        self.assertEqual(record["rounds"][0]["survival_time"]["AGY"], 240)

    def test_survival_null_when_absent(self):
        record = self._make({"survival_r1": None, "survival_r2": None})
        self.assertIsNone(record["rounds"][0]["survival_time"]["KIL"])
        self.assertIsNone(record["rounds"][0]["survival_time"]["AGY"])

    def test_engine_names_and_versions_recorded(self):
        record = self._make({})
        self.assertEqual(record["robots"]["robot_1"]["engine_name"], "kilo.KiloRobot")
        self.assertIsNone(record["robots"]["robot_1"]["engine_version"])
        self.assertEqual(record["robots"]["robot_2"]["engine_name"], "ag.robo.AegisPrime")
        self.assertEqual(record["robots"]["robot_2"]["engine_version"], "1.0")


# ---------------------------------------------------------------------------
# Tests for should_rerun
# ---------------------------------------------------------------------------

class TestShouldRerun(unittest.TestCase):
    def _record(self, status, classification):
        return {"status": status, "classification": classification}

    def test_infrastructure_error_triggers_rerun(self):
        self.assertTrue(rb.should_rerun(self._record("error", "infrastructure")))

    def test_robot_error_does_not_trigger_rerun(self):
        self.assertFalse(rb.should_rerun(self._record("error", "robot")))

    def test_completed_does_not_trigger_rerun(self):
        self.assertFalse(rb.should_rerun(self._record("completed", None)))

    def test_robot_failed_to_load_does_not_trigger_rerun(self):
        self.assertFalse(rb.should_rerun(self._record("robot_failed_to_load", "robot")))


# ---------------------------------------------------------------------------
# Tests for rerun_id
# ---------------------------------------------------------------------------

class TestRerunId(unittest.TestCase):
    def test_suffix_appended(self):
        self.assertEqual(rb.rerun_id("S01-M1-A-R01"), "S01-M1-A-R01-RERUN1")

    def test_all_ids_get_suffix(self):
        for bid in ("S01-M6-B-R25", "S01-M3-A-R07"):
            self.assertTrue(rb.rerun_id(bid).endswith("-RERUN1"))


# ---------------------------------------------------------------------------
# Tests for robot_spec
# ---------------------------------------------------------------------------

class TestRobotSpec(unittest.TestCase):
    def test_kil_spec(self):
        with patch.object(rb, "load_submission_meta", side_effect=_fake_submission_meta):
            self.assertEqual(rb.robot_spec("KIL"), "kilo.KiloRobot*")

    def test_cop_spec_default_package(self):
        with patch.object(rb, "load_submission_meta", side_effect=_fake_submission_meta):
            self.assertEqual(rb.robot_spec("COP"), "CopilotPulse*")

    def test_all_four_have_star_suffix(self):
        with patch.object(rb, "load_submission_meta", side_effect=_fake_submission_meta):
            for code in ("KIL", "AGY", "COD", "COP"):
                self.assertTrue(rb.robot_spec(code).endswith("*"))


# ---------------------------------------------------------------------------
# Tests for run_one_battle (subprocess mocked)
# ---------------------------------------------------------------------------

class TestRunOneBattle(unittest.TestCase):
    def setUp(self):
        self.spec = FAKE_SCHEDULE["battles"][0]  # KIL vs AGY
        self.config = {}
        self.meta_patcher = patch.object(
            rb, "load_submission_meta", side_effect=_fake_submission_meta
        )
        self.meta_patcher.start()

    def tearDown(self):
        self.meta_patcher.stop()

    def _run(self, java_stdout=GOOD_JAVA_OUTPUT, returncode=0, stderr="",
             timeout=False):
        log: list[str] = []
        # subprocess.run is called twice: once for java -version, once for BattleRunner
        # The timeout only affects the BattleRunner call (second call)
        jdk_proc = _make_process(
            stdout="", returncode=0,
            stderr='openjdk version "21.0.13.1" 2026-11-17\n'
        )
        if timeout:
            battle_side_effect = subprocess.TimeoutExpired(cmd="java", timeout=120)
            with patch("subprocess.run") as mock_run:
                mock_run.side_effect = [jdk_proc, battle_side_effect]
                record = rb.run_one_battle(self.spec, self.config, "cfg_hash", log)
        else:
            battle_proc = _make_process(java_stdout, returncode, stderr)
            with patch("subprocess.run") as mock_run:
                mock_run.side_effect = [jdk_proc, battle_proc]
                record = rb.run_one_battle(self.spec, self.config, "cfg_hash", log)
        return record, log

    def test_successful_battle_winner_robot_1(self):
        record, _ = self._run()
        self.assertEqual(record["status"], "completed")
        self.assertEqual(record["rounds"][0]["winner"], "KIL")
        self.assertEqual(record["rounds"][0]["official_score"]["KIL"], 500)

    def test_draw_recorded(self):
        draw_output = json.dumps({
            "status": "completed", "classification": None, "winner": "draw",
            "score_r1": 300, "score_r2": 300,
            "damage_r1": 100, "damage_r2": 100,
            "turns": 200, "failure_detail": None,
        })
        record, _ = self._run(java_stdout=draw_output)
        self.assertEqual(record["rounds"][0]["winner"], "draw")

    def test_infrastructure_error_exit_1(self):
        record, _ = self._run(java_stdout="", returncode=1,
                              stderr="engine init failed")
        self.assertEqual(record["status"], "error")
        self.assertEqual(record["classification"], "infrastructure")

    def test_robot_failed_to_load(self):
        record, _ = self._run(java_stdout=ROBOT_LOAD_FAIL_OUTPUT, returncode=0)
        self.assertEqual(record["status"], "robot_failed_to_load")
        self.assertEqual(record["classification"], "robot")

    def test_timeout_produces_infrastructure_error(self):
        record, log = self._run(timeout=True)
        self.assertEqual(record["status"], "error")
        self.assertEqual(record["classification"], "infrastructure")
        self.assertTrue(any("TIMEOUT" in line for line in log))

    def test_malformed_json_produces_infrastructure_error(self):
        record, _ = self._run(java_stdout="not json at all", returncode=0)
        self.assertEqual(record["status"], "error")
        self.assertEqual(record["classification"], "infrastructure")

    def test_battle_id_in_record(self):
        record, _ = self._run()
        self.assertEqual(record["battle_id"], "S01-M1-A-R01")

    def test_engine_metadata_in_record(self):
        record, _ = self._run()
        self.assertEqual(record["engine"]["version"], rb.ENGINE_VERSION)
        self.assertEqual(record["engine"]["sha256"], rb.ENGINE_SHA256)

    def test_winner_robot_2(self):
        output = json.dumps({
            "status": "completed", "classification": None, "winner": "robot_2",
            "score_r1": 100, "score_r2": 500,
            "damage_r1": 40, "damage_r2": 180,
            "turns": 300, "failure_detail": None,
        })
        record, _ = self._run(java_stdout=output)
        self.assertEqual(record["rounds"][0]["winner"], "AGY")


# ---------------------------------------------------------------------------
# Tests for schedule loading
# ---------------------------------------------------------------------------

class TestLoadSchedule(unittest.TestCase):
    def test_loads_battles_from_json(self):
        with tempfile.NamedTemporaryFile(mode="w", suffix=".json", delete=False) as f:
            json.dump(FAKE_SCHEDULE, f)
            fname = f.name
        try:
            battles = rb.load_schedule(Path(fname))
            self.assertEqual(len(battles), 2)
            self.assertEqual(battles[0]["battle_id"], "S01-M1-A-R01")
        finally:
            os.unlink(fname)


# ---------------------------------------------------------------------------
# Tests for hash verification (mocked)
# ---------------------------------------------------------------------------

class TestVerifyHashes(unittest.TestCase):
    def test_all_match_passes(self):
        def fake_hash(path):
            # Extract code from path
            parts = str(path).split("/")
            # competitors/<name>/
            idx = parts.index("competitors") if "competitors" in parts else -1
            if idx >= 0:
                name = parts[idx + 1]
                code = {v: k for k, v in rb.CODE_TO_DIR.items()}.get(name)
                if code:
                    return rb.FROZEN_HASHES[code]
            return "0" * 64

        log: list[str] = []
        with patch.object(rb, "_artifact_hash_command", side_effect=fake_hash):
            # Should not raise
            rb.verify_hashes(log)
        self.assertTrue(any("MATCH" in line for line in log))

    def test_mismatch_raises(self):
        log: list[str] = []
        with patch.object(rb, "_artifact_hash_command", return_value="0" * 64):
            with self.assertRaises(RuntimeError) as ctx:
                rb.verify_hashes(log)
        self.assertIn("HASH MISMATCH", str(ctx.exception))


if __name__ == "__main__":
    unittest.main()
