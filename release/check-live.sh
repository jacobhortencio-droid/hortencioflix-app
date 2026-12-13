#!/usr/bin/env bash
set -euo pipefail

# Run from the source checkout. Keep the exact snapshots inspected for packaging.
source_root=$(git rev-parse --show-toplevel)
cd "$source_root"
channel=${1:?release channel required}
snapshot=${2:?snapshot directory required}
mkdir -p "$snapshot"
git ls-remote --refs origin > "$snapshot/refs.txt"
observed=()
for feed in apk apk-beta; do
  sha=$(awk -v ref="refs/heads/$feed" '$2 == ref {print $1}' "$snapshot/refs.txt")
  if [[ -z "$sha" ]]; then
    if [[ "$feed" == apk ]]; then
      echo "O ramo apk é necessário para validar o histórico publicado." >&2
      exit 1
    fi
    continue
  fi
  git fetch --no-tags origin "$sha"
  printf '%s\n' "$sha" > "$snapshot/$feed.ref"
  git show "$sha:Hortencioflix-android.apk" > "$snapshot/$feed.apk"
  git show "$sha:Hortencioflix-roku.zip" > "$snapshot/$feed.zip"
  code=$(python3 scripts/release.py observe --apk "$snapshot/$feed.apk")
  [[ -n "$code" ]]
  observed+=("$code")
done
# Legacy tags encode Android versionCode in the last field. New releases
# additionally claim an immutable versionCode tag shared by both channels.
while read -r code; do
  [[ -z "$code" ]] || observed+=("$code")
done < <(sed -nE 's@^.*[[:space:]]refs/tags/(v1\.9\.|hf-android-code-)([0-9]+)(-beta)?$@\2@p' "$snapshot/refs.txt")
printf '%s\n' "${observed[@]}" > "$snapshot/codes.txt"
if [[ "${3:-}" == observe ]]; then exit 0; fi
check=()
for code in "${observed[@]}"; do check+=(--published-code "$code"); done
python3 scripts/release.py check --channel "$channel" "${check[@]}"
