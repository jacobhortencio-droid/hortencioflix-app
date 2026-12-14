#!/usr/bin/env bash
set -euo pipefail

out=${1:?absolute output zip path required}
# Fixed ZIP time lets unchanged Roku trees reproduce the same package.
TZ=UTC git archive --format=zip --mtime='1980-01-01T00:00:00Z' --output="$out" HEAD:roku manifest source components images sounds fonts LEIA-ME.md
unzip -t "$out" >/dev/null
if unzip -Z1 "$out" | grep -Fx 'source/seed.json'; then
  echo "O ZIP contém configurações pessoais." >&2
  exit 1
fi
