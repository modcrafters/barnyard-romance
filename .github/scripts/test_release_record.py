"""Check the record of finished uploads that keeps a rerun or a retry from uploading a jar twice."""
import contextlib
import importlib.util
import io
import json
from pathlib import Path
import tempfile
import unittest
import zipfile


SCRIPTS = Path(__file__).resolve().parent
SPEC = importlib.util.spec_from_file_location("release_record", SCRIPTS / "release-record.py")
record = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(record)

MODRINTH = "Modrinth 0.0.9+1.21.1"
CURSEFORGE = "CurseForge Barnyard Romance 0.0.9 for NeoForge 1.21.1"


def zipped(text):
    data = io.BytesIO()
    with zipfile.ZipFile(data, "w") as archive:
        archive.writestr("release-record.txt", text)
    return data.getvalue()


def artifact(number, expired=False, head_repository=1):
    return {"id": number, "name": "release-record-0.0.9", "expired": expired,
            "workflow_run": {"repository_id": 1, "head_repository_id": head_repository}}


class ReleaseRecordTest(unittest.TestCase):
    def setUp(self):
        temp = tempfile.TemporaryDirectory(prefix="release-record-test-")
        self.addCleanup(temp.cleanup)
        self.file = Path(temp.name) / "release-record.txt"

    # Runs fetch against a GitHub that has these artifacts, with their zips by id.
    def fetch(self, artifacts, zips, required=False):
        def api(path):
            if path.endswith("/zip"):
                return zips[int(path.split("/")[-2])]
            self.assertIn("name=release-record-0.0.9", path)
            return json.dumps({"total_count": len(artifacts), "artifacts": artifacts}).encode()
        with contextlib.redirect_stdout(io.StringIO()):
            record.fetch(self.file, "modcrafters/barnyard-romance", "0.0.9", required, api)

    def test_an_upload_is_found_once_added(self):
        self.file.touch()
        self.assertIsNone(record.find(self.file, MODRINTH))
        record.add(self.file, MODRINTH, "jkkUpyb2")
        self.assertEqual(record.find(self.file, MODRINTH), "jkkUpyb2")
        self.assertIsNone(record.find(self.file, CURSEFORGE))

    def test_a_name_that_only_starts_the_same_is_not_found(self):
        record.add(self.file, "Modrinth 0.0.9+26.3+fabric", "gtslChnD")
        self.assertIsNone(record.find(self.file, "Modrinth 0.0.9+26.3"))

    def test_a_missing_record_stops_the_upload(self):
        with self.assertRaises(FileNotFoundError):
            record.find(self.file, MODRINTH)

    def test_a_first_release_starts_an_empty_record(self):
        self.fetch([], {})
        self.assertEqual(self.file.read_text(encoding="utf-8"), "")

    def test_the_records_of_every_earlier_run_count(self):
        self.fetch([artifact(1), artifact(2)], {
            1: zipped(f"{MODRINTH}\tjkkUpyb2\n"),
            2: zipped(f"{MODRINTH}\tjkkUpyb2\n{CURSEFORGE}\t9893945\n"),
        })
        self.assertEqual(self.file.read_text(encoding="utf-8").splitlines(),
                         [f"{MODRINTH}\tjkkUpyb2", f"{CURSEFORGE}\t9893945"])

    def test_a_forks_artifact_is_not_a_record(self):
        self.fetch([artifact(1, head_repository=2)], {1: zipped(f"{MODRINTH}\tfake\n")})
        self.assertIsNone(record.find(self.file, MODRINTH))

    def test_a_retry_without_a_record_stops(self):
        for artifacts in ([], [artifact(1, expired=True)], [artifact(1, head_repository=2)]):
            with self.subTest(artifacts=artifacts), self.assertRaisesRegex(ValueError, "No record"):
                self.fetch(artifacts, {}, required=True)
            self.assertFalse(self.file.exists())

    def test_a_retry_may_find_an_empty_record(self):
        self.fetch([artifact(1)], {1: zipped("")}, required=True)
        self.assertEqual(self.file.read_text(encoding="utf-8"), "")


class ReleaseRecordWorkflowTest(unittest.TestCase):
    def test_the_release_and_its_retry_read_the_record_first_and_always_save_it(self):
        for name, fetch in (("release.yml", 'release-record.py fetch "$TAG"'),
                            ("retry-release.yml", 'release-record.py fetch "$TAG" --required')):
            with self.subTest(workflow=name):
                text = (SCRIPTS.parent / "workflows" / name).read_text(encoding="utf-8")
                read = text.index(fetch)
                upload = text.index("release-publish.sh upload")
                save = text.index("name: Keep the record of what was uploaded")
                self.assertLess(read, upload)
                self.assertLess(upload, save)
                step = text[save:save + 420]
                self.assertIn("if: ${{ always() && steps.record.outcome == 'success' }}", step)
                self.assertIn("overwrite: true", step)


if __name__ == "__main__":
    unittest.main()
