#!/usr/bin/env bash
# Draws the stages of this run and how they ended. GitHub shows the result as a picture.
set -euo pipefail

mark() {
  case "$1" in
    success) echo "✅ passed" ;;
    failure) echo "❌ failed" ;;
    *) echo "⏭️ not run" ;;
  esac
}

{
  cat <<MAP
## Pipeline

\`\`\`mermaid
mindmap
  root(("Expense Tracker"))
    style["1. Code style"]
      ktlint["ktlint: $(mark "$KTLINT")"]
      detekt["detekt: $(mark "$DETEKT")"]
    lines["2. Line count: $(mark "$LINES_RESULT")"]
MAP
  if [ "$LINES_RESULT" = success ]; then
    cat <<MAP
      code["$CODE lines of code"]
      comments["$COMMENTS lines with only a comment"]
      tests["$TESTS lines of test code"]
MAP
  fi
  echo '    map["3. Mind map"]'
  echo '```'
} >> "${GITHUB_STEP_SUMMARY:-/dev/stdout}"
