#!/usr/bin/env bash
# Counts the Kotlin lines of the app and of its tests. $1 is the path of cloc.
# Writes a table for the summary, and the numbers for the later stages.
set -euo pipefail

count() { perl "$1" --include-lang=Kotlin --json --quiet "${@:3}" | jq -r ".Kotlin.$2 // 0"; }

main=app/src/main
tests=(app/src/test app/src/androidTest)
code=$(count "$1" code "$main")
comments=$(count "$1" comment "$main")
blank=$(count "$1" blank "$main")
unit=$(count "$1" code app/src/test)
device=$(count "$1" code app/src/androidTest)
test_comments=$(count "$1" comment "${tests[@]}")
test_blank=$(count "$1" blank "${tests[@]}")

cat >> "${GITHUB_STEP_SUMMARY:-/dev/stdout}" <<TABLE
## Lines of Kotlin

| | Code | Only a comment | Blank |
|---|---:|---:|---:|
| App | $code | $comments | $blank |
| Tests | $((unit + device)) | $test_comments | $test_blank |

Test code: $unit lines of unit tests and $device lines of device tests.
A line with code and a comment counts as code.
TABLE

printf '%s\n' "code=$code" "comments=$comments" "tests=$((unit + device))" >> "${GITHUB_OUTPUT:-/dev/stdout}"
