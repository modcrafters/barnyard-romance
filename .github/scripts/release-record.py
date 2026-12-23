"""Keeps the record of what a release has uploaded, so that running it again uploads only the rest.

The stores can't say: CurseForge's upload API lists no files, and Modrinth answers 404 for a project that isn't public.
The record has one line for each finished upload: its name, a tab and the id the store gave it. Each run saves it as an
artifact named after the tag, even when the run fails, and the next run starts from every record saved for the tag.

Usage:
  release-record.py fetch <tag> [--required]
  release-record.py find <upload>
  release-record.py add <upload> <id>
RELEASE_RECORD is the record's file. fetch also needs GITHUB_REPOSITORY and GH_TOKEN. find prints the id, or nothing.
"""
import io
import json
import os
from pathlib import Path
import subprocess
import sys
from urllib.parse import quote
import zipfile


def github(path):
    return subprocess.run(["gh", "api", path], check=True, stdout=subprocess.PIPE).stdout


def find(file, upload):
    for line in Path(file).read_text(encoding="utf-8").splitlines():
        name, _, upload_id = line.partition("\t")
        if name == upload:
            return upload_id
    return None


def add(file, upload, upload_id):
    with open(file, "a", encoding="utf-8", newline="\n") as record:
        record.write(f"{upload}\t{upload_id}\n")


def fetch(file, repository, tag, required, api=github):
    listed = json.loads(api(f"repos/{repository}/actions/artifacts?per_page=100&name={quote(f'release-record-{tag}')}"))
    # A fork's pull request can save an artifact under any name, so only this repository's own runs count.
    records = [artifact for artifact in listed["artifacts"] if not artifact["expired"]
               and artifact["workflow_run"]["head_repository_id"] == artifact["workflow_run"]["repository_id"]]
    if required and not records:
        raise ValueError(f"No record of what the failed release of {tag} uploaded, so a retry could upload jars twice. "
                         "Check both stores and add what's missing by hand.")
    lines = {}
    for artifact in records:
        with zipfile.ZipFile(io.BytesIO(api(f"repos/{repository}/actions/artifacts/{artifact['id']}/zip"))) as archive:
            for line in archive.read("release-record.txt").decode("utf-8").splitlines():
                lines[line] = None
    Path(file).write_text("".join(f"{line}\n" for line in lines), encoding="utf-8", newline="\n")
    print(f"Already uploaded for {tag}: {len(lines)}")
    for line in lines:
        print("  " + line.replace("\t", " "))


def main(args):
    file = os.environ["RELEASE_RECORD"]
    if args[:1] == ["fetch"] and (len(args) == 2 or args[2:] == ["--required"]):
        fetch(file, os.environ["GITHUB_REPOSITORY"], args[1], len(args) == 3)
    elif args[:1] == ["find"] and len(args) == 2:
        print(find(file, args[1]) or "", end="")
    elif args[:1] == ["add"] and len(args) == 3:
        add(file, args[1], args[2])
    else:
        sys.exit(__doc__)


if __name__ == "__main__":
    try:
        main(sys.argv[1:])
    except ValueError as error:
        sys.exit(str(error))
