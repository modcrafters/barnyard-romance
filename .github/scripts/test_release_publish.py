"""Check which jar the publish script takes for each loader, against temporary jar folders."""
import os
from pathlib import Path
import subprocess
import tempfile
import unittest


SCRIPT = Path(__file__).resolve().with_name("release-publish.sh")
BASH = os.environ.get("BASH_EXECUTABLE", "bash")
VERSION = "0.0.9"
JARS = [
    f"barnyard_romance-forge-1.12.2-{VERSION}.jar",
    f"barnyard_romance-forge-1.20.1-{VERSION}.jar",
    f"barnyard_romance-neoforge-1.21.1-{VERSION}.jar",
    f"barnyard_romance-fabric-26.3-{VERSION}.jar",
    f"barnyard_romance-neoforge-26.3-{VERSION}.jar",
]


class ReleasePublishClassifyTest(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory(prefix="release-publish-test-")
        self.addCleanup(self.temp.cleanup)
        self.root = Path(self.temp.name)

    def jar(self, folder, name):
        path = self.root / folder / name
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_bytes(b"PK")
        return path

    def classify(self):
        # Paths go to bash relative to the jar folder, so Git Bash and Linux bash read them alike.
        return subprocess.run([BASH, str(SCRIPT), "classify", ".", VERSION], cwd=self.root, capture_output=True, text=True)

    def test_five_jars_one_per_loader_in_order(self):
        for name in JARS:
            self.jar("jars-" + name.split("-")[2], name)
        result = self.classify()
        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertEqual([Path(line).name for line in result.stdout.splitlines()], JARS)

    def test_sources_and_scenario_jars_are_ignored(self):
        for name in JARS:
            self.jar("jars", name)
        self.jar("jars", f"barnyard_romance-forge-1.12.2-{VERSION}-sources.jar")
        self.jar("jars", f"barnyard_romance_scenarios-forge-1.12.2-{VERSION}.jar")
        result = self.classify()
        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertEqual([Path(line).name for line in result.stdout.splitlines()], JARS)

    def test_a_missing_1_12_2_jar_stops_the_release(self):
        for name in JARS[1:]:
            self.jar("jars", name)
        result = self.classify()
        self.assertNotEqual(result.returncode, 0)
        self.assertIn(f"Missing barnyard_romance-forge-1.12.2-{VERSION}.jar", result.stderr)

    def test_two_1_12_2_jars_stop_the_release(self):
        for name in JARS:
            self.jar("jars", name)
        self.jar("again", JARS[0])
        result = self.classify()
        self.assertNotEqual(result.returncode, 0)
        self.assertIn("Two Forge 1.12.2 jars", result.stderr)

    def test_a_missing_newer_jar_still_stops_the_release(self):
        for name in JARS[:-1]:
            self.jar("jars", name)
        result = self.classify()
        self.assertNotEqual(result.returncode, 0)
        self.assertIn(f"Missing barnyard_romance-neoforge-26.3-{VERSION}.jar", result.stderr)


class MavenWorkflowTest(unittest.TestCase):
    """A failed upload skips the maven job, so the retry has to publish there itself."""

    def test_the_release_and_its_retry_both_publish_to_the_maven(self):
        workflows = SCRIPT.parent.parent / "workflows"
        for name in ("release.yml", "retry-release.yml"):
            text = (workflows / name).read_text(encoding="utf-8")
            self.assertIn("uses: ./.github/workflows/publish-maven.yml", text, name)
        self.assertIn("publishModPublicationToReleaseRepository", (workflows / "publish-maven.yml").read_text(encoding="utf-8"))


if __name__ == "__main__":
    unittest.main()
