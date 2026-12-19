#!/bin/sh
# Test the Crafting Kingdom rules headlessly and fail on assertions or compiler errors.
#   NVGT=/path/to/nvgt ./run_test.sh
NVGT=${NVGT:-nvgt}
case "$NVGT" in */*) NVGT=$(cd "$(dirname "$NVGT")" && pwd)/$(basename "$NVGT") ;; esac
ROOT=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd) || exit 1
WORK=$(mktemp -d "${TMPDIR:-/tmp}/crafting-kingdom-test.XXXXXX") || exit 1
cp "$ROOT"/*.nvgt "$WORK/" || exit 1
status=0
(cd "$WORK" && "$NVGT" -q test_ck.nvgt) > "$WORK/test.log" 2>&1 || status=1
cat "$WORK/test.log"
if ! grep -Fxq 'CRAFTING KINGDOM OK' "$WORK/test.log" || grep -Eiq 'FAIL|Compilation error|ERROR:' "$WORK/test.log"; then status=1; fi
printf 'Logs and isolated sources retained at %s\n' "$WORK"
exit "$status"
