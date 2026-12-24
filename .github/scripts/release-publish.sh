#!/usr/bin/env bash
# Publishes the five jars for one tag: Forge 1.12.2, Forge 1.20.1, NeoForge 1.21.1, Fabric 26.3, and
# NeoForge 26.3. Each loader gets its own Modrinth version and CurseForge file, so the download button
# is the jar for that loader. The Forge 1.20.1 jar also loads on NeoForge 1.20.1, so its
# version and file carry both loaders. GitHub gets one release with all five attached.
# Usage:
#   release-publish.sh check-env
#   release-publish.sh classify <jars-dir> <version>
#   release-publish.sh upload <version> <changelog-file> <jars-dir>
# upload skips what RELEASE_RECORD says an earlier run has uploaded, and adds what it uploads (see release-record.py).
set -euo pipefail

die() { echo "$1" >&2; exit 1; }

user_agent='modcrafters/barnyard-romance (release)'
# Fabric API on Modrinth. The loader itself is selected with the loaders field.
fabric_api='P7dR8mSH'
here=$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)

check_env() {
  local missing=()
  [[ -n "${MODRINTH_TOKEN:-}" ]] || missing+=(MODRINTH_TOKEN)
  [[ -n "${CURSEFORGE_TOKEN:-}" ]] || missing+=(CURSEFORGE_TOKEN)
  [[ -n "${MODRINTH_PROJECT_ID:-}" ]] || missing+=(MODRINTH_PROJECT_ID)
  [[ -n "${CURSEFORGE_PROJECT_ID:-}" ]] || missing+=(CURSEFORGE_PROJECT_ID)
  if [[ ${#missing[@]} -gt 0 ]]; then
    die "Missing ${missing[*]}. Tokens are repository secrets. Project ids are repository variables."
  fi
  [[ "$MODRINTH_PROJECT_ID" =~ ^[A-Za-z0-9]+$ ]] || die "MODRINTH_PROJECT_ID should be the id from the Modrinth project page"
  [[ "$CURSEFORGE_PROJECT_ID" =~ ^[0-9]+$ ]] || die "CURSEFORGE_PROJECT_ID should be the number from the CurseForge project page"
}

# Sets forge_112, forge_120, neo_121, fabric_263, and neo_263. A sources jar, or a jar from another version, is
# ignored.
classify() {
  local dir=$1 version=$2 jar base
  forge_112='' forge_120='' neo_121='' fabric_263='' neo_263=''
  [[ -d "$dir" ]] || die "No jar directory at ${dir}"
  while IFS= read -r jar; do
    base=$(basename "$jar")
    case "$base" in
      "barnyard_romance-forge-1.12.2-${version}.jar")
        [[ -z "$forge_112" ]] || die "Two Forge 1.12.2 jars named ${base}"
        forge_112=$jar
        ;;
      "barnyard_romance-forge-1.20.1-${version}.jar")
        [[ -z "$forge_120" ]] || die "Two Forge 1.20.1 jars named ${base}"
        forge_120=$jar
        ;;
      "barnyard_romance-neoforge-1.21.1-${version}.jar")
        [[ -z "$neo_121" ]] || die "Two NeoForge 1.21.1 jars named ${base}"
        neo_121=$jar
        ;;
      "barnyard_romance-fabric-26.3-${version}.jar")
        [[ -z "$fabric_263" ]] || die "Two Fabric 26.3 jars named ${base}"
        fabric_263=$jar
        ;;
      "barnyard_romance-neoforge-26.3-${version}.jar")
        [[ -z "$neo_263" ]] || die "Two NeoForge 26.3 jars named ${base}"
        neo_263=$jar
        ;;
    esac
  done < <(find "$dir" -type f -name '*.jar' | sort)
  [[ -n "$forge_112" ]] || die "Missing barnyard_romance-forge-1.12.2-${version}.jar"
  [[ -n "$forge_120" ]] || die "Missing barnyard_romance-forge-1.20.1-${version}.jar"
  [[ -n "$neo_121" ]] || die "Missing barnyard_romance-neoforge-1.21.1-${version}.jar"
  [[ -n "$fabric_263" ]] || die "Missing barnyard_romance-fabric-26.3-${version}.jar"
  [[ -n "$neo_263" ]] || die "Missing barnyard_romance-neoforge-26.3-${version}.jar"
}

http_code() {
  local out=$1
  shift
  local code
  code=$(curl -sS -o "$out" -w "%{http_code}" "$@") || die "The request did not complete"
  printf '%s' "$code"
}

curseforge_game_versions() {
  python3 "$here/curseforge-version-ids.py" "$versions_file" "$types_file" "$@"
}

already_uploaded() {
  local id
  id=$(python3 "$here/release-record.py" find "$1") || die "Couldn't read the record of what's uploaded"
  [[ -n "$id" ]] || return 1
  echo "$1 was uploaded by an earlier run (${id})"
}

# Records an upload from the store's answer. It's up by now, so it counts even if the answer has no id.
record_upload() {
  local name=$1 answer=$2 id
  id=$(jq -r '.id // "unknown"' "$answer") || id=unknown
  echo "${name} published (${id:-unknown})"
  python3 "$here/release-record.py" add "$name" "${id:-unknown}"
}

# loaders is one Modrinth loader, or several separated by spaces.
modrinth_upload() {
  local version_number=$1 name=$2 loaders=$3 game=$4 jar=$5
  local encoded code deps
  if already_uploaded "Modrinth ${version_number}"; then
    return 0
  fi
  encoded=$(jq -nr --arg value "$version_number" '$value|@uri')
  code=$(http_code "$work/exists.json" \
    -H "User-Agent: ${user_agent}" \
    -H "Authorization: ${MODRINTH_TOKEN}" \
    "https://api.modrinth.com/v2/project/${MODRINTH_PROJECT_ID}/version/${encoded}")
  if [[ "$code" == 200 ]]; then
    echo "Modrinth ${version_number} already exists"
    return 0
  fi
  [[ "$code" == 404 ]] || {
    echo "Modrinth lookup for ${version_number} returned ${code}" >&2
    cat "$work/exists.json" >&2
    exit 1
  }
  if [[ "$loaders" == fabric ]]; then
    deps="[{\"project_id\":\"${fabric_api}\",\"dependency_type\":\"required\"}]"
  else
    deps='[]'
  fi
  jq -n \
    --rawfile changelog "$notes" \
    --arg name "$name" \
    --arg version_number "$version_number" \
    --arg project_id "$MODRINTH_PROJECT_ID" \
    --arg version_type "$release_type" \
    --arg game "$game" \
    --arg loaders "$loaders" \
    --argjson dependencies "$deps" \
    '{
      name: $name,
      version_number: $version_number,
      changelog: $changelog,
      dependencies: $dependencies,
      game_versions: [$game],
      version_type: $version_type,
      loaders: ($loaders | split(" ")),
      featured: true,
      project_id: $project_id,
      file_parts: ["jar"],
      primary_file: "jar",
      status: "listed",
      requested_status: "listed",
      environment: "client_and_server"
    }' > "$work/modrinth.json"
  code=$(http_code "$work/created.json" \
    -H "User-Agent: ${user_agent}" \
    -H "Authorization: ${MODRINTH_TOKEN}" \
    -F "data=<${work}/modrinth.json;type=application/json" \
    -F "jar=@${jar};filename=$(basename "$jar")" \
    https://api.modrinth.com/v2/version)
  [[ "$code" == 200 ]] || {
    echo "Modrinth upload of ${version_number} returned ${code}" >&2
    cat "$work/created.json" >&2
    exit 1
  }
  record_upload "Modrinth ${version_number}" "$work/created.json"
}

curseforge_upload() {
  local display=$1 loader=$2 jar=$3 game_versions=$4
  local code relations='null'
  if already_uploaded "CurseForge ${display}"; then
    return 0
  fi
  [[ "$loader" == Fabric ]] && relations='{"projects":[{"slug":"fabric-api","type":"requiredDependency"}]}'
  jq -n \
    --rawfile changelog "$notes" \
    --arg display "$display" \
    --arg release_type "$release_type" \
    --argjson game_versions "$game_versions" \
    --argjson relations "$relations" \
    '{
      changelog: $changelog,
      changelogType: "markdown",
      displayName: $display,
      gameVersions: $game_versions,
      releaseType: $release_type
    } + (if $relations == null then {} else {relations: $relations} end)' > "$work/curseforge.json"
  code=$(http_code "$work/uploaded.json" \
    -H "X-Api-Token: ${CURSEFORGE_TOKEN}" \
    -F "metadata=<${work}/curseforge.json;type=application/json" \
    -F "file=@${jar};filename=$(basename "$jar")" \
    "https://minecraft.curseforge.com/api/projects/${CURSEFORGE_PROJECT_ID}/upload-file")
  [[ "$code" == 200 ]] || {
    echo "CurseForge upload of ${display} returned ${code}" >&2
    cat "$work/uploaded.json" >&2
    exit 1
  }
  record_upload "CurseForge ${display}" "$work/uploaded.json"
}

github_release() {
  local tag=$1
  shift
  if gh release view "$tag" >/dev/null 2>&1; then
    echo "GitHub release ${tag} already exists"
  else
    local -a args=(release create "$tag" --title "Barnyard Romance ${tag#v}" --notes-file "$notes")
    [[ "$release_type" == release ]] || args+=(--prerelease)
    gh "${args[@]}"
  fi
  gh release upload "$tag" --clobber "$@"
  echo "GitHub release ${tag} has the jars"
}

upload() {
  local version=$1
  notes=$2
  local jars=$3 code cf_forge_112 cf_forge_120 cf_neo_121 cf_fabric_263 cf_neo_263
  check_env
  [[ -f "$notes" ]] || die "No changelog at ${notes}"
  [[ -n "${TAG:-}" ]] || die "TAG is missing"
  [[ -f "${RELEASE_RECORD:-}" ]] || die "RELEASE_RECORD has to be the record release-record.py fetched"
  case "${RELEASE_TYPE:-}" in
    alpha|beta|release) release_type=$RELEASE_TYPE ;;
    *) die "RELEASE_TYPE has to be alpha, beta, or release" ;;
  esac
  classify "$jars" "$version"
  work=$(mktemp -d)
  trap 'rm -f "$work/"*.json; rmdir "$work"' EXIT

  code=$(http_code "$work/versions.json" \
    -H "X-Api-Token: ${CURSEFORGE_TOKEN}" \
    https://minecraft.curseforge.com/api/game/versions)
  [[ "$code" == 200 ]] || {
    echo "CurseForge game versions returned ${code}" >&2
    cat "$work/versions.json" >&2
    exit 1
  }
  versions_file=$work/versions.json
  types_file=$work/types.json
  code=$(http_code "$types_file" \
    -H "X-Api-Token: ${CURSEFORGE_TOKEN}" \
    https://minecraft.curseforge.com/api/game/version-types)
  [[ "$code" == 200 ]] || {
    echo "CurseForge game version types returned ${code}" >&2
    cat "$types_file" >&2
    exit 1
  }

  # Resolve every target before the first upload, so a catalog error cannot
  # leave a release published only on Modrinth. The Forge 1.20.1 file names NeoForge too.
  cf_forge_112=$(curseforge_game_versions 1.12.2 Forge "Java 8")
  cf_forge_120=$(curseforge_game_versions 1.20.1 Forge,NeoForge "Java 17")
  cf_neo_121=$(curseforge_game_versions 1.21.1 NeoForge "Java 21")
  cf_fabric_263=$(curseforge_game_versions 26.3 Fabric "Java 25")
  cf_neo_263=$(curseforge_game_versions 26.3 NeoForge "Java 25")

  modrinth_upload "${version}+1.12.2" "Barnyard Romance ${version} for Forge 1.12.2" forge 1.12.2 "$forge_112"
  modrinth_upload "${version}+1.20.1" "Barnyard Romance ${version} for Forge 1.20.1" "forge neoforge" 1.20.1 "$forge_120"
  modrinth_upload "${version}+1.21.1" "Barnyard Romance ${version} for NeoForge 1.21.1" neoforge 1.21.1 "$neo_121"
  modrinth_upload "${version}+26.3+fabric" "Barnyard Romance ${version} for Fabric 26.3" fabric 26.3 "$fabric_263"
  modrinth_upload "${version}+26.3+neoforge" "Barnyard Romance ${version} for NeoForge 26.3" neoforge 26.3 "$neo_263"

  curseforge_upload "Barnyard Romance ${version} for Forge 1.12.2" Forge "$forge_112" "$cf_forge_112"
  curseforge_upload "Barnyard Romance ${version} for Forge 1.20.1" Forge "$forge_120" "$cf_forge_120"
  curseforge_upload "Barnyard Romance ${version} for NeoForge 1.21.1" NeoForge "$neo_121" "$cf_neo_121"
  curseforge_upload "Barnyard Romance ${version} for Fabric 26.3" Fabric "$fabric_263" "$cf_fabric_263"
  curseforge_upload "Barnyard Romance ${version} for NeoForge 26.3" NeoForge "$neo_263" "$cf_neo_263"

  github_release "$TAG" "$forge_112" "$forge_120" "$neo_121" "$fabric_263" "$neo_263"
}

[[ $# -ge 1 ]] || die "Usage: release-publish.sh check-env|classify|upload ..."
cmd=$1
shift
case "$cmd" in
  check-env) check_env ;;
  classify)
    [[ $# -eq 2 ]] || die "Usage: release-publish.sh classify <jars-dir> <version>"
    classify "$1" "$2"
    printf '%s\n' "$forge_112" "$forge_120" "$neo_121" "$fabric_263" "$neo_263"
    ;;
  upload)
    [[ $# -eq 3 ]] || die "Usage: release-publish.sh upload <version> <changelog> <jars-dir>"
    upload "$1" "$2" "$3"
    ;;
  *) die "Unknown command: ${cmd}" ;;
esac
