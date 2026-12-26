#!/usr/bin/env bash
# The lab's privacy tiers over this repository's whole history, which the lab's own scan never reads:
# every added or removed line, every path, every author and committer. Prints where, never what.
# Exit 0 clean, 1 a hit, 77 without the lab checkout or its identity list.
set -euo pipefail
cd "$(dirname "$0")/.."

lab="$PWD"
while [ ! -f "$lab/partlab.example.toml" ]; do
  [ "$lab" != / ] || { echo "privacy-history: no lab checkout above" >&2; exit 77; }
  lab="$(dirname "$lab")"
done
rules="$lab/tools/partlab/privacy"
identity="${LAB_IDENTITY_FILE:-${XDG_CONFIG_HOME:-$HOME/.config}/partlab/identity.txt}"
[ -f "$identity" ] || { echo "privacy-history: no $identity" >&2; exit 77; }

scratch="$(mktemp -d)"
trap 'rm -rf "$scratch"' EXIT
patterns() { grep -v '^#' "$1" | grep . || true; }
patterns "$rules/patterns.public.txt" >"$scratch/shape"
patterns "$identity" >"$scratch/identity"
patterns "$rules/forbidden-paths.txt" >"$scratch/paths"
# Content lines only: a diff's index line holds abbreviated hashes, which match short strings, and
# so do an LFS pointer's generated hash and size.
git log -p --all --format='commit %H' | awk '/^commit /{ c = $2; next }
  /^[+-](oid sha256:[0-9a-f]+|size [0-9]+)$/ { next }
  /^[+-]/ && !/^(\+\+\+|---) / { print c ": " $0 }' >"$scratch/lines"
git log --all --format='%an <%ae>%n%cn <%ce>' | sort -u >"$scratch/people"
git log --all --name-only --format= | sort -u >"$scratch/files"

hits=0
report() { echo "privacy-history: $1" >&2; hits=1; }
others="$(grep -v -x -F '62891252+partwright@users.noreply.github.com' <(sed 's/.*<\(.*\)>/\1/' "$scratch/people") || true)"
[ -z "$others" ] || report "an author or committer other than partwright's noreply address"
n="$(grep -E -c -f "$scratch/shape" "$scratch/lines" || true)"
[ "$n" -eq 0 ] || report "$n line(s) shaped like a credential, in: $(grep -E -f "$scratch/shape" "$scratch/lines" | cut -d: -f1 | sort -u | tr '\n' ' ')"
i=0
while IFS= read -r literal; do
  i=$((i + 1))
  commits="$(grep -F -i -- "$literal" "$scratch/lines" "$scratch/files" "$scratch/people" | cut -d: -f2 | sort -u | tr '\n' ' ' || true)"
  [ -z "$commits" ] || report "identity entry #$i in: $commits"
done <"$scratch/identity"
bad="$(grep -E -f "$scratch/paths" "$scratch/files" || true)"
[ -z "$bad" ] || report "a forbidden path was committed: $(echo "$bad" | tr '\n' ' ')"
# What the identity list cannot hold: the tailnet's addresses and an absolute home path.
n="$(grep -E -c '(^|[^0-9.])100\.(6[4-9]|[7-9][0-9]|1[01][0-9]|12[0-7])\.[0-9]+\.[0-9]+|\.ts\.net|/Users/[a-z]|/home/[a-z]' "$scratch/lines" || true)"
[ "$n" -eq 0 ] || report "$n line(s) with a tailnet address or a home path"

[ "$hits" -eq 0 ] && echo "privacy-history: $(wc -l <"$scratch/lines" | tr -d ' ') lines, $(wc -l <"$scratch/files" | tr -d ' ') paths, clean"
exit "$hits"
