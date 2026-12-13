#!/usr/bin/env bash
set -euo pipefail

channel=${1:?release channel required}
bundle=$(realpath "${2:?signed bundle directory required}")
case "$channel" in
  stable) feed=apk; latest=true ;;
  beta) feed=apk-beta; latest=false ;;
  *) exit 1 ;;
esac
deployment_sha=$(git rev-parse HEAD)
[[ "$deployment_sha" == "${GITHUB_SHA:?}" && "${GITHUB_REF:?}" == refs/heads/main ]]
source_sha=${3:-$deployment_sha}
[[ "$source_sha" =~ ^[a-f0-9]{40}$ ]]
git merge-base --is-ancestor "$source_sha" "$deployment_sha"
config=$(python3 scripts/release.py config --channel "$channel" --format github)
version=$(sed -n 's/^android_version=//p' <<< "$config")
code=$(sed -n 's/^android_code=//p' <<< "$config")
[[ -n "$version" && -n "$code" ]]
tag="v$version"
code_tag="hf-android-code-$code"
snapshot_tag="hf-$channel-artifact-$source_sha"
assets=(Hortencioflix-android.apk Hortencioflix-roku.zip release.json SHA256SUMS)
feed_files=("${assets[@]}" release-notes.md version.txt roku-version.txt)
verify=(python3 scripts/release.py validate --channel "$channel" --commit "$source_sha" --bundle "$bundle")

feed_name() {
  # A partir de 144, o nome antigo deve devolver 404 aos clientes Android afetados.
  if [[ "$channel" == stable && "$1" == release.json && "$code" -ge 144 ]]; then
    printf '%s\n' release-v2.json
  else
    printf '%s\n' "$1"
  fi
}

feed_bytes() {
  if [[ "$1" == SHA256SUMS && "$(feed_name release.json)" == release-v2.json ]]; then
    sed 's/  release\.json$/  release-v2.json/' "$bundle/$1"
  else
    cat "$bundle/$1"
  fi
}

work=$(mktemp -d "$RUNNER_TEMP/hf-publication.XXXXXXXX")
cleanup() {
  if [[ -d "$work/feed" ]]; then git worktree remove "$work/feed"; fi
  rm -r "$work"
}
trap cleanup EXIT
bash release/check-live.sh "$channel" "$work/previous" observe
refs="$work/previous/refs.txt"
version_ref=$(awk -v ref="refs/tags/$tag" '$2 == ref {print $1}' "$refs")
code_ref=$(awk -v ref="refs/tags/$code_tag" '$2 == ref {print $1}' "$refs")
snapshot_ref=$(awk -v ref="refs/tags/$snapshot_tag" '$2 == ref {print $1}' "$refs")
if [[ -n "$version_ref" || -n "$code_ref" || -n "$snapshot_ref" ]]; then
  # A failed publication can resume with the same CI bundle after the push.
  [[ "$version_ref" == "$source_sha" && "$code_ref" == "$source_sha" ]]
  "${verify[@]}"
  published=$(cat "$work/previous/$feed.ref")
  [[ -z "$snapshot_ref" || "$snapshot_ref" == "$published" ]]
  for asset in "${feed_files[@]}"; do
    git show "$published:$(feed_name "$asset")" > "$work/published-file"
    feed_bytes "$asset" | cmp - "$work/published-file"
  done
else
  if ! awk -v sha="$deployment_sha" '$2 == "refs/heads/main" && $1 == sha {found=1} END{exit !found}' "$refs"; then
    echo "O main avançou durante a validação. Prepara um candidato para o HEAD atual." >&2
    exit 1
  fi
  observed=()
  while read -r value; do observed+=(--published-code "$value"); done < "$work/previous/codes.txt"
  python3 scripts/release.py check --channel "$channel" "${observed[@]}"
  for archive in "$work"/previous/*.zip; do verify+=(--published-roku "$archive"); done
  "${verify[@]}"
  previous="$work/previous/$feed.ref"
  if [[ ! -f "$previous" ]]; then previous="$work/previous/apk.ref"; fi
  git worktree add --detach "$work/feed" "$(cat "$previous")"
  if [[ "$channel" == stable && "$code" -ge 144 && -e "$work/feed/release.json" ]]; then
    echo "O índice legado de manifestos precisa de estar suspenso." >&2
    exit 1
  fi
  for asset in "${feed_files[@]}"; do
    name=$(feed_name "$asset")
    feed_bytes "$asset" > "$work/feed/$name"
    git -C "$work/feed" add "$name"
  done
  git -C "$work/feed" -c user.name='GitHub Actions' -c user.email='41898282+github-actions[bot]@users.noreply.github.com' \
    commit -m "Hortêncioflix $version ($source_sha)"
  git tag "$tag" "$source_sha"
  git tag "$code_tag" "$source_sha"
  git -C "$work/feed" tag "$snapshot_tag" HEAD
  git -C "$work/feed" push --atomic origin "HEAD:refs/heads/$feed" "refs/tags/$tag" "refs/tags/$code_tag" "refs/tags/$snapshot_tag"
fi

if ! gh release view "$tag" --json isDraft > "$work/release.json"; then
  flags=()
  if [[ "$channel" == beta ]]; then flags+=(--prerelease); fi
  gh release create "$tag" --verify-tag --draft --title "Hortêncioflix $version" \
    --notes-file "$bundle/release-notes.md" "${flags[@]}"
fi
gh release view "$tag" --json isDraft,isPrerelease,assets > "$work/release.json"
draft=$(python3 -c '
import json, sys
release = json.load(sys.stdin)
if release["isPrerelease"] != (sys.argv[1] == "beta"):
    sys.exit("A publicação existente no GitHub está registada no canal incorreto.")
print(str(release["isDraft"]).lower())
' "$channel" < "$work/release.json")
mkdir "$work/remote-assets"
for asset in "${assets[@]}"; do
  if python3 -c 'import json,sys; sys.exit(not any(a["name"]==sys.argv[1] for a in json.load(sys.stdin)["assets"]))' "$asset" < "$work/release.json"; then
    gh release download "$tag" --pattern "$asset" --dir "$work/remote-assets"
    cmp "$work/remote-assets/$asset" "$bundle/$asset"
  else
    [[ "$draft" == true ]]
    gh release upload "$tag" "$bundle/$asset"
  fi
done
if [[ "$draft" == true ]]; then
  gh release edit "$tag" --draft=false --latest="$latest"
fi
