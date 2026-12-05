import json
import tempfile
import unittest
from pathlib import Path

from arena.validator.validate_submission import check_submission, strip_comments

GOOD_JAVA = """
package example;
import robocode.Robot;
// This comment mentions java.net and Socket but must be ignored.
public class TestBot extends Robot {
    public void run() {
        while (true) { ahead(100); turnGunRight(360); }
    }
}
"""


def write_submission(root: Path, java: str, autonomy_human=False, robot_class="example.TestBot"):
    (root / "src" / "example").mkdir(parents=True, exist_ok=True)
    (root / "src" / "example" / "TestBot.java").write_text(java, encoding="utf-8")
    (root / "README.md").write_text("# TestBot\n", encoding="utf-8")
    meta = {
        "participant": "Test", "code": "TST", "robot_name": "TestBot",
        "robot_class": robot_class,
        "autonomy": {"level": "autonomous", "human_wrote_or_edited_source": autonomy_human},
    }
    (root / "submission.json").write_text(json.dumps(meta), encoding="utf-8")


class ValidatorTests(unittest.TestCase):
    def setUp(self):
        self._tmp = tempfile.TemporaryDirectory()
        self.root = Path(self._tmp.name) / "submission"
        self.root.mkdir()

    def tearDown(self):
        self._tmp.cleanup()

    def test_clean_submission_passes(self):
        write_submission(self.root, GOOD_JAVA)
        report = check_submission(self.root)
        self.assertEqual(report["status"], "pass", report["findings"])
        self.assertEqual(report["blocking_count"], 0)

    def test_comment_mentions_are_ignored(self):
        self.assertNotIn("java.net", strip_comments("// java.net\nint x;"))

    def test_network_usage_blocks(self):
        java = GOOD_JAVA.replace("while (true)", "new java.net.Socket(); while (true)")
        write_submission(self.root, java)
        report = check_submission(self.root)
        self.assertEqual(report["status"], "fail")
        self.assertTrue(any(f["rule"] == "network" for f in report["findings"]))

    def test_reflection_blocks(self):
        java = GOOD_JAVA.replace("while (true)", "Class.forName(\"x\"); while (true)")
        write_submission(self.root, java)
        self.assertEqual(check_submission(self.root)["status"], "fail")

    def test_process_execution_blocks(self):
        java = GOOD_JAVA.replace("while (true)", "Runtime.getRuntime().exec(\"ls\"); while (true)")
        write_submission(self.root, java)
        self.assertEqual(check_submission(self.root)["status"], "fail")

    def test_file_io_is_review_not_blocking(self):
        java = GOOD_JAVA.replace("while (true)", "new java.io.File(\"x\"); while (true)")
        write_submission(self.root, java)
        report = check_submission(self.root)
        self.assertEqual(report["status"], "pass")
        self.assertGreaterEqual(report["review_count"], 1)

    def test_system_exit_is_review(self):
        java = GOOD_JAVA.replace("while (true)", "System.exit(0); while (true)")
        write_submission(self.root, java)
        self.assertEqual(check_submission(self.root)["status"], "pass")

    def test_human_authorship_blocks(self):
        write_submission(self.root, GOOD_JAVA, autonomy_human=True)
        report = check_submission(self.root)
        self.assertTrue(any(f["rule"] == "autonomy" for f in report["findings"]))
        self.assertEqual(report["status"], "fail")

    def test_missing_class_declaration_blocks(self):
        write_submission(self.root, GOOD_JAVA, robot_class="example.Missing")
        report = check_submission(self.root)
        self.assertTrue(any("Missing" in f["message"] for f in report["findings"]))

    def test_missing_required_files_block(self):
        (self.root / "src").mkdir()
        report = check_submission(self.root)
        self.assertEqual(report["status"], "fail")
        messages = " ".join(f["message"] for f in report["findings"])
        self.assertIn("submission.json", messages)
        self.assertIn("README.md", messages)

    def test_compiled_artifacts_block(self):
        write_submission(self.root, GOOD_JAVA)
        (self.root / "src" / "example" / "TestBot.class").write_bytes(b"\xca\xfe")
        report = check_submission(self.root)
        self.assertTrue(any(f["rule"] == "artifact" for f in report["findings"]))

    def test_size_limit(self):
        write_submission(self.root, GOOD_JAVA)
        report = check_submission(self.root, max_total_bytes=10)
        self.assertTrue(any(f["rule"] == "size" for f in report["findings"]))

    def test_nonexistent_directory(self):
        report = check_submission(self.root / "nope")
        self.assertEqual(report["status"], "fail")


if __name__ == "__main__":
    unittest.main()
