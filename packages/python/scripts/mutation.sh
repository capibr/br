#!/usr/bin/env bash
# Mutation gate for one Python package: run from packages/python/<name>.
#
# mutmut exits 0 even when mutants survive, so this script reads the results and fails
# unless every mutant was killed (the same 100% floor as Infection's minMsi in PHP).
set -euo pipefail

rm -rf mutants
mutmut run

# `mutmut results` lists every mutant that was not killed (survived, timeout, suspicious,
# no tests, skipped); an empty list means all of them were killed.
not_killed="$(mutmut results 2>/dev/null | grep -E '^\s+\S+: ' || true)"
total="$(mutmut results --all true 2>/dev/null | grep -cE '^\s+\S+: ' || true)"

if [[ -n "$not_killed" ]]; then
    echo "Mutants not killed:"
    echo "$not_killed"
    echo "Run 'mutmut show <name>' to see each one."
    exit 1
fi

echo "Mutation score: ${total}/${total} killed (100%)."
