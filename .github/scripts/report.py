#!/usr/bin/env python3
"""Prints the report of a run: how the checks ended, the line count and a mind map of what changed in the app.

$BASE is the commit to compare with. The mind map comes from the commits and the changed Kotlin files since then.
"""
import os
import re
import subprocess

MAX_COMMITS = 15
MAX_FILES = 8
APP = "app/src/main/java/com/roaa/expensetracker/"
AREAS = [
    ("Screens", [APP + "redesign/screens/"]),
    ("Shared UI", [APP + "redesign/ui/"]),
    ("Logic", [APP + "redesign/logic/"]),
    ("Data", [APP + "redesign/data/", APP + "database/", APP + "model/"]),
    ("Phone features", [APP + "redesign/system/"]),
    ("Widget", [APP + "widgets/"]),
    ("Tests", ["app/src/test/", "app/src/androidTest/"]),
    ("Other app code", ["app/src/"]),
]
RESULTS = {"success": "✅ Passed", "failure": "❌ Failed"}


def git(*args):
    return subprocess.run(["git", *args], check=True, capture_output=True, text=True).stdout


def node(depth, text):
    """One line of the map, without the characters that mean something to Mermaid."""
    text = re.sub(r"[^\w .,:/'()+-]", "", text.replace('"', "'")).strip()
    return f'{"  " * depth}n["{text}"]'


def words(path):
    name = path.rsplit("/", 1)[-1].removesuffix(".kt")
    return re.sub(r"(?<=[a-z])(?=[A-Z])", " ", name)


def changes(base):
    """The changed Kotlin files by area, those with the most changed lines first, and how many were removed."""
    status = dict(reversed(line.split("\t")) for line in git("diff", "--name-status", "--no-renames", base, "HEAD", "--", "app/src/*.kt").splitlines())
    areas, removed = {}, 0
    for line in git("diff", "--numstat", "--no-renames", base, "HEAD", "--", "app/src/*.kt").splitlines():
        added, deleted, path = line.split("\t")
        if status[path] == "D":
            removed += 1
            continue
        area = next(name for name, folders in AREAS if path.startswith(tuple(folders)))
        areas.setdefault(area, []).append((int(added) + int(deleted), words(path), status[path] == "A"))
    return {name: sorted(areas[name], reverse=True) for name, _ in AREAS if name in areas}, removed


def mind_map(base):
    lines = ["mindmap", '  root(("Changes in the app"))']
    commits = git("log", "--no-merges", "--reverse", "--format=%s", f"{base}..HEAD").splitlines()
    if commits:
        lines.append(node(2, "What was done"))
        if len(commits) > MAX_COMMITS:
            lines.append(node(3, f"{len(commits) - MAX_COMMITS} earlier commits"))
        lines += [node(3, subject) for subject in commits[-MAX_COMMITS:]]
    areas, removed = changes(base)
    for name, files in areas.items():
        lines.append(node(2, f"{name}: {len(files)}"))
        lines += [node(3, text + (" (new)" if new else "")) for _, text, new in files[:MAX_FILES]]
        if len(files) > MAX_FILES:
            lines.append(node(3, f"and {len(files) - MAX_FILES} more"))
    if removed:
        lines.append(node(2, f"Removed files: {removed}"))
    # Every line needs its own id
    return "\n".join(line.replace('n["', f'n{i}["', 1) if line.lstrip().startswith('n["') else line for i, line in enumerate(lines))


def result(name):
    return RESULTS.get(os.environ.get(name, ""), "⏭️ Not run")


print(f"""## Code report

| Check | Result |
|---|---|
| ktlint | {result("KTLINT")} |
| detekt | {result("DETEKT")} |

{os.environ.get("LINES_TABLE") or "The lines were not counted because a check failed."}

## What changed in the app

```mermaid
{mind_map(git("merge-base", os.environ["BASE"], "HEAD").strip())}
```

The number after a name is how many Kotlin files changed there. The files with the most changed lines come first.""")
