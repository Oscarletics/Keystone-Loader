#!/bin/bash
# Checks the packages built by `./gradlew --offline assemble --continue`: every Prism and server zip exists for all 9
# versions, has no duplicate entries, and carries all four example mods (Glow Berries, Starloom, Python Berries,
# Starloom Python). There is no separate -prism-python zip. Run it after assemble; exits 1 on any problem.
cd "$(dirname "$0")/.." || exit 1
python3 - <<'PY'
import glob, os, sys, zipfile, re
VERSIONS = ["26.4.1", "26.4", "26.3", "26.2", "26.1.2", "26.1.1", "26.1", "1.21.1", "1.20.1"]
MODS = ["glowberries", "starloom", "pythonberries", "starloom-python"]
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
    for kind in ("prism", "server"):
        name = "Keystone-%s-%s.zip" % (v, kind)
        p = find(name)
        if not p:
            problems.append(name + ": not built"); continue
        jars, dup = mods(p)
        if dup: problems.append("%s: duplicate entries %s" % (name, dup))
        for m in MODS:
            n = len(which(jars, m))
            if n != 1: problems.append("%s: expected one %s jar, found %d" % (name, m, n))
    extra = find("Keystone-%s-prism-python.zip" % v)
    if extra: problems.append("Keystone-%s-prism-python.zip: still built (%s)" % (v, extra))
stray = [p for p in glob.glob("*/build/distributions/*-prism-python.zip")]
for p in stray:
    msg = p + ": prism-python zip should not be built"
    if msg not in problems and not any(p in x for x in problems): problems.append(msg)
if problems:
    print("PACKAGE CHECK FAILED"); [print(" -", x) for x in problems]; sys.exit(1)
print("PACKAGE CHECK OK: %d versions x (prism, server), no prism-python zips" % len(VERSIONS))
PY
