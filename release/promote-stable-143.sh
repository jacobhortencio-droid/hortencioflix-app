#!/usr/bin/env bash
set -euo pipefail

mode=${1:?check or publish required}
bundle=$(realpath "${2:?signed artifact directory required}")
migration=$(realpath "${3:?migration report required}")
[[ "$mode" == check || "$mode" == publish ]]

source_sha=2a45bb237cf91aaf7d3816f161e069d0984716b6
feed_sha=92d4f5a6673e4330ea08337c0608e7f147a4902a
deployment_sha=$(git rev-parse HEAD)
git merge-base --is-ancestor "$source_sha" "$deployment_sha"
# Promote the APK and ZIP that were tested. Only distribution, QA and
# documentation files may differ from the signed commit.
git diff --exit-code "$source_sha" "$deployment_sha" -- . \
  ':(exclude)docs/**' ':(exclude)MASTER_ROADMAP.md' ':(exclude)CHANGELOG.md' \
  ':(exclude)scripts/android-catalog-smoke.py' \
  ':(exclude)scripts/tests/test_release_publication.py' \
  ':(exclude).github/workflows/build.yml' \
  ':(exclude).github/workflows/curador.yml' \
  ':(exclude).github/workflows/promote-stable-143.yml' \
  ':(exclude)release/promote-stable-143.sh' ':(exclude)release/publish.sh'
if ! git show "$deployment_sha:.github/workflows/build.yml" | awk '
  /^  workflow_dispatch:/ { manual = 1 }
  /^  push:/ || /git push.* (-f|--force)([[:space:]]|$)/ { legacy = 1 }
  END { exit !(manual && !legacy) }
'; then
  echo "O workflow legado de publicação ainda está presente." >&2
  exit 1
fi

(
  cd "$bundle"
  sha256sum --check --strict <<'HASHES'
b4cc4109737dcb4763d4d355804826b4678d17e6773aeacc6ebbd813344147db  Hortencioflix-android.apk
a4b88b3af113c764732166beb9c303137f66b58970ccb7ebc72288533ac8e0a8  Hortencioflix-roku.zip
09f7dd7d15bbd534e9f4329550dfcdd5d507c908a0be969ec06cd64f719e75a6  release.json
edac1744ad3fd9693eceb4f9dd4ff64d86e448d720a698a00432ba92f69fc895  SHA256SUMS
b37b03eceaff2ca2568c727d81110bd7934ee809ea6c32160a7783c66521f117  release-notes.md
ce660d02aae1f96074c02f015218f8c56a388ea98e104761e4e337336c73669c  version.txt
f6b7b72f936348d91e1ca46a78006d8422bb3829dbd31d6d672f85b9ce7dd4a6  roku-version.txt
HASHES
)
printf '%s  %s\n' 57e7f4b56edb32255d484c64d07d52412fb4e1544312b3e6a4d29c51c9fa1e3c "$migration" | sha256sum --check --strict
python3 scripts/release.py validate --channel stable --commit "$source_sha" --bundle "$bundle"

snapshot="refs/tags/hf-stable-artifact-$source_sha"
refs=$(git ls-remote --refs origin refs/heads/apk "$snapshot")
feed=$(awk '$2 == "refs/heads/apk" {print $1}' <<< "$refs")
published=$(awk -v ref="$snapshot" '$2 == ref {print $1}' <<< "$refs")
# Require the tested public baseline, or the exact already pushed snapshot
# if a GitHub Release or a CDN verification needs to be resumed.
if [[ "$feed" != "$feed_sha" && ( -z "$feed" || "$feed" != "$published" ) ]]; then
  echo "O feed Stable já não corresponde à referência da migração 135 → 143." >&2
  exit 1
fi

if [[ "$mode" == check ]]; then exit 0; fi
bash release/publish.sh stable "$bundle" "$source_sha"

repo=https://raw.githubusercontent.com/jacobhortencio-droid/hortencioflix-app
for file in version.txt roku-version.txt release.json; do
  curl -fsS --retry 4 --retry-all-errors --max-time 45 "$repo/apk/$file?release=$source_sha" | cmp - "$bundle/$file"
done
for file in Hortencioflix-android.apk Hortencioflix-roku.zip; do
  curl -fsS --retry 4 --retry-all-errors --max-time 90 "$repo/$snapshot/$file" | cmp - "$bundle/$file"
done
