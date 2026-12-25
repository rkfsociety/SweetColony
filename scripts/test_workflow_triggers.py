import pathlib
import unittest

WORKFLOW_PATH = (
    pathlib.Path(__file__).resolve().parents[1]
    / ".github"
    / "workflows"
    / "android-release.yml"
)


class WorkflowTriggerTests(unittest.TestCase):
    """Регрессия триггеров и условия публикации workflow Android release."""

    @classmethod
    def setUpClass(cls):
        cls.text = WORKFLOW_PATH.read_text(encoding="utf-8")

    def test_push_checks_cover_sources_tests_and_build_config(self):
        self.assertIn("workflow_dispatch:", self.text)
        self.assertIn("push:\n    branches: [main]", self.text)
        for pattern in (
            '"version.properties"',
            '".github/workflows/android-release.yml"',
            '"app/**"',
            '"build.gradle.kts"',
            '"settings.gradle.kts"',
            '"scripts/**"',
        ):
            self.assertIn(pattern, self.text)

    def test_release_publication_stays_gated(self):
        self.assertIn("sign-and-release:", self.text)
        self.assertIn("needs.build.outputs.publish == 'true'", self.text)
        self.assertIn("environment: release-signing", self.text)

    def test_unit_tests_remain_mandatory(self):
        self.assertIn("-p 'test_*.py'", self.text)
        self.assertIn('"::error::No host unit-test task found"', self.text)
        self.assertIn("No actual JVM unit tests executed", self.text)


if __name__ == "__main__":
    unittest.main()
