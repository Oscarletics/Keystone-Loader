#!/bin/bash
# Checks the packages built by `./gradlew --offline assemble --continue`: every Prism and server zip exists for all 7
# versions, has no duplicate entries, and carries the right example mods (plain Prism zips: Java examples only, so a plain
# install never downloads GraalPy; -prism-python and server zips: all four). Run it after assemble; exits 1 on any problem.
cd "$(dirname "$0")/.." || exit 1
python3 - <<'PY'
import glob, os, sys, zipfile, re
VERSIONS = ["26.4.1", "26.4", "26.3", "26.2", "26.1.2", "26.1.1", "26.1", "1.21.1", "1.20.1"]
JAVA = ["glowberries", "starloom"]
PY = ["pythonberries", "starloom-python"]
problems = []

def find(name):
    hits = glob.glob("*/build/distributions/" + name)
    return hits[0] if hits else None

def mods(path):
    with zipfile.ZipFile(path) as z:
        names = z.namelist()
        dup = sorted({n for n in names if names.count(n) > 1})
        jars = [os.path.basename(n) for n in names if re.search(r"(^|/)(minecraft/)?mods/[^/]+\.jar$", n)]
    return jars, dup

def which(jars, mod):
    # "starloom-0.1.0..." must not match "starloom-python-0.1.0..."
    return [j for j in jars if re.match(re.escape(mod) + r"-\d", j)]

for v in VERSIONS:
    for kind, want, forbid in (("prism", JAVA, PY), ("prism-python", JAVA + PY, []), ("server", JAVA + PY, [])):
        name = "Keystone-%s-%s.zip" % (v, kind)
        p = find(name)
        if not p:
            problems.append(name + ": not built"); continue
        jars, dup = mods(p)
        if dup: problems.append("%s: duplicate entries %s" % (name, dup))
        for m in want:
            n = len(which(jars, m))
            if n != 1: problems.append("%s: expected one %s jar, found %d" % (name, m, n))
        for m in forbid:
            if which(jars, m): problems.append("%s: must not contain %s (plain installs would download GraalPy)" % (name, m))
if problems:
    print("PACKAGE CHECK FAILED"); [print(" -", x) for x in problems]; sys.exit(1)
print("PACKAGE CHECK OK: %d versions x (prism, prism-python, server)" % len(VERSIONS))
PY
