#!/usr/bin/env python3
"""Prints the report of a run: how the checks ended, the line count and a mind map of what changed in the app.

$BASE is the commit to compare with. The mind map comes from the commits and the changed Kotlin files since then.
"""
import os
import re
import subprocess

MAX_COMMITS = 15
MAX_FILES = 5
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
COLORS = ["#FDE7C3", "#D6E8FF", "#DDF3D8", "#F3DDF5", "#FFD9D6", "#D5F2EE", "#FFF3B8", "#E4E0FB", "#E6E6E6", "#F0DCCB"]
RESULTS = {"success": "✅ Passed", "failure": "❌ Failed"}


def git(*args):
    return subprocess.run(["git", *args], check=True, capture_output=True, text=True).stdout


def clean(text):
    """The text without the characters that mean something to Mermaid."""
    return re.sub(r"[^\w .,:/'()+-]", "", text.replace('"', "'")).strip()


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
    """The app in the middle and a box for each area, half of them on each side. A flowchart, as its boxes never overlap."""
    boxes = []
    commits = git("log", "--no-merges", "--reverse", "--format=%s", f"{base}..HEAD").splitlines()
    if commits:
        earlier = [f"{len(commits) - MAX_COMMITS} earlier commits"] if len(commits) > MAX_COMMITS else []
        boxes.append(("What was done", earlier + [f"- {subject}" for subject in commits[-MAX_COMMITS:]]))
    areas, removed = changes(base)
    for name, files in areas.items():
        more = [f"and {len(files) - MAX_FILES} more"] if len(files) > MAX_FILES else []
        boxes.append((f"{name}: {len(files)}", [text + (" (new)" if new else "") for _, text, new in files[:MAX_FILES]] + more))
    if removed:
        boxes.append((f"Removed files: {removed}", []))

    # Fills the shorter side first, so that both end up about as tall
    height = {"left": 0, "right": 0}
    lines = ['%%{init: {"flowchart": {"wrappingWidth": 340}}}%%', "flowchart LR", '  app(("Changes<br>in the app"))']
    for i, (title, items) in enumerate(boxes):
        side = min(height, key=height.get)
        height[side] += sum(1 + len(item) // 40 for item in items) + 3
        lines.append(f'  b{i}["' + "<br>".join([f"<b>{clean(title)}</b>", *map(clean, items)]) + '"]')
        lines.append(f"  b{i} --- app" if side == "left" else f"  app --- b{i}")
        lines.append(f"  style b{i} fill:{COLORS[i % len(COLORS)]},stroke:#888,color:#111")
    return "\n".join([*lines, "  style app fill:#E8961A,stroke:#888,color:#111"])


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
