#!/usr/bin/env bash
# Replays every tests/scenarios/*.in through the real program and compares the
# output with the stored *.out file. Use --update to rewrite the stored files.
set -u
cd "$(dirname "$0")/.."
SIM=build/simulator
[ -x "$SIM" ] || { echo "Build first: make"; exit 2; }

pass=0; fail=0
for input in tests/scenarios/*.in; do
    name=$(basename "$input" .in)
    expected="tests/scenarios/$name.out"
    flags="--no-menu"
    case "$name" in full_*) flags="" ;; esac
    actual=$("$SIM" $flags < "$input")
    if [ "${1:-}" = "--update" ]; then
        printf '%s\n' "$actual" > "$expected"
        echo "updated $expected"
    elif [ "$actual" = "$(cat "$expected")" ]; then
        echo "PASS  $name"; pass=$((pass+1))
    else
        echo "FAIL  $name"; fail=$((fail+1))
        diff <(printf '%s\n' "$actual") "$expected" | head -20
    fi
done
[ "${1:-}" = "--update" ] && exit 0
echo "$pass scenario(s) passed, $fail failed"
[ "$fail" -eq 0 ]
