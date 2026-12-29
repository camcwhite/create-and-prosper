#!/usr/bin/env python3
"""Carries generate.py changes over to src/main/resources without losing upstream's hand edits.

Since 1.0.5.1 upstream has edited src/main/resources by hand (mixin list, machine tooltips, oxygen extractor models...)
without updating generate.py, so regenerating the whole folder would undo those edits. This runs the generator twice,
as it was at a git revision and as it is now, and three-way merges only what changed between both runs.

Usage: python3 -I tools/sync_resources.py <vanilla_folder> [base_revision, HEAD by default]

Commit src/main/resources together with the generator change it came from: the base revision must match the resources.
"""
import io
import os
import subprocess
import sys
import tarfile
import tempfile

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, "src", "main", "resources")


def generate(tools, vanilla, out):
    subprocess.run([sys.executable, "-I", os.path.join(tools, "generate.py"), vanilla, out], check=True, stdout=subprocess.DEVNULL)


def read(path):
    if not os.path.isfile(path):
        return None
    with open(path, "rb") as f:
        return f.read()


def files(root):
    return {os.path.relpath(os.path.join(d, f), root) for d, _, fs in os.walk(root) for f in fs}


def main():
    vanilla = os.path.abspath(sys.argv[1])
    base_rev = sys.argv[2] if len(sys.argv) > 2 else "HEAD"
    conflicts = []
    with tempfile.TemporaryDirectory() as tmp:
        tar = subprocess.run(["git", "archive", base_rev, "tools"], cwd=ROOT, check=True, stdout=subprocess.PIPE).stdout
        with tarfile.open(fileobj=io.BytesIO(tar)) as t:
            t.extractall(tmp)
        old, new = os.path.join(tmp, "old"), os.path.join(tmp, "new")
        generate(os.path.join(tmp, "tools"), vanilla, old)
        generate(os.path.join(ROOT, "tools"), vanilla, new)
        for rel in sorted(files(old) | files(new)):
            before, after = read(os.path.join(old, rel)), read(os.path.join(new, rel))
            target = os.path.join(RES, rel)
            current = read(target)
            if before == after or current == after:
                continue
            if current == before:                       # never edited by hand: take the new version
                if after is None:
                    os.remove(target)
                else:
                    os.makedirs(os.path.dirname(target), exist_ok=True)
                    with open(target, "wb") as f:
                        f.write(after)
            elif None in (before, after, current) or b"\0" in current:
                conflicts.append(rel)
                continue
            else:
                merge = subprocess.run(["git", "merge-file", target, os.path.join(old, rel), os.path.join(new, rel)])
                if merge.returncode:
                    conflicts.append(rel)
            print(("deleted " if after is None else "updated ") + rel)
    if conflicts:
        sys.exit("CONFLICTS, fix by hand:\n  " + "\n  ".join(conflicts))


if __name__ == "__main__":
    main()
