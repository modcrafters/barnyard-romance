"""Check which jar the publish script takes for each loader, against temporary jar folders."""
import json
import os
from pathlib import Path
import subprocess
import sys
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


# The stores, faked: every request is noted, and the one named by FAIL is refused.
STORES = r'''
source "$1" check-env
python3() { "$TEST_PYTHON" "$@"; }
curseforge_game_versions() { echo '[1]'; }
github_release() { echo "GitHub $1" >> uploads.txt; }
http_code() {
  local out=$1 url=${!#}
  case "$url" in
    */api/game/versions|*/api/game/version-types) echo '[]' > "$out"; printf 200; return ;;
    https://api.modrinth.com/v2/project/*) printf 404; return ;;
    https://api.modrinth.com/v2/version) name="Modrinth $(jq -r .version_number "$work/modrinth.json")" ;;
    */upload-file) name="CurseForge $(jq -r .displayName "$work/curseforge.json")" ;;
    *) echo "Unexpected network request: $url" >&2; exit 1 ;;
  esac
  if [[ "$name" == "${FAIL:-}" ]]; then
    echo 'Gateway Timeout' > "$out"
    printf 504
    return
  fi
  echo "$name" >> uploads.txt
  echo '{"id": 7}' > "$out"
  printf 200
}
upload "$2" notes.md .
'''


class ReleaseRetryTest(unittest.TestCase):
    def setUp(self):
        temp = tempfile.TemporaryDirectory(prefix="release-retry-test-")
        self.addCleanup(temp.cleanup)
        self.root = Path(temp.name)
        for name in JARS:
            (self.root / name).write_bytes(b"PK")
        (self.root / "notes.md").write_text("- Release notes.\n", encoding="utf-8")

    def upload(self, fail=""):
        env = dict(os.environ, MODRINTH_TOKEN="test", CURSEFORGE_TOKEN="test", MODRINTH_PROJECT_ID="test",
                   CURSEFORGE_PROJECT_ID="123", TAG=VERSION, RELEASE_TYPE="release", RELEASE_RECORD="record.txt",
                   TEST_PYTHON=Path(sys.executable).as_posix(), FAIL=fail)
        return subprocess.run([BASH, "-c", STORES, "test", SCRIPT.as_posix(), VERSION], cwd=self.root, env=env,
                              capture_output=True, text=True)

    def test_a_retry_uploads_only_what_the_failed_release_did_not(self):
        (self.root / "record.txt").touch()
        failing = f"CurseForge Barnyard Romance {VERSION} for NeoForge 1.21.1"
        failed = self.upload(failing)
        self.assertNotEqual(failed.returncode, 0)
        self.assertIn("returned 504", failed.stderr)
        first = (self.root / "uploads.txt").read_text(encoding="utf-8").splitlines()
        self.assertEqual(len(first), 7, first)

        retried = self.upload()
        self.assertEqual(retried.returncode, 0, retried.stderr)
        uploads = (self.root / "uploads.txt").read_text(encoding="utf-8").splitlines()
        self.assertEqual(len(uploads), 11, uploads)
        self.assertEqual(len(set(uploads)), 11, uploads)
        self.assertEqual(uploads[7], failing)
        self.assertIn(f"Modrinth {VERSION}+1.21.1 was uploaded by an earlier run (7)", retried.stdout)

    def test_nothing_is_uploaded_without_a_record(self):
        result = self.upload()
        self.assertNotEqual(result.returncode, 0)
        self.assertIn("RELEASE_RECORD", result.stderr)
        self.assertFalse((self.root / "uploads.txt").exists())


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
