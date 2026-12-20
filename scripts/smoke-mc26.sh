#!/usr/bin/env bash
# Server (and optional headless client) example-mod smokes for every 26.x release
# we want to test. The adapter is compiled against 26.3; -Pkeystone.mc26.version
# only selects the game jar and run directory.
#
# Usage:
#   JAVA_HOME=/path/to/jdk25 ./scripts/smoke-mc26.sh
#   MC26_VERSIONS="26.3 26.2" SMOKE_CLIENT=1 ./scripts/smoke-mc26.sh
set -euo pipefail
root=$(cd "$(dirname "$0")/.." && pwd)
cd "$root"
if [ -z "${JAVA_HOME:-}" ]; then
  echo "Set JAVA_HOME to a JDK 25 install (Minecraft 26.x requires it)." >&2
  exit 1
fi
export PATH="$JAVA_HOME/bin:$PATH"
versions=${MC26_VERSIONS:-"26.4.1 26.4 26.3 26.2 26.1.2 26.1.1 26.1"}
fail=0
for v in $versions; do
  echo "==== server $v ===="
  if ! ./gradlew --no-daemon :keystone-adapter-26x:runServer \
      -Pkeystone.acceptEula=true -Pkeystone.smokeTest=true \
      -Pkeystone.mc26.version="$v"; then
    echo "FAIL server $v (gradle exit)"
    fail=1
    continue
  fi
  # Gradle runServer can exit 0 even if the server crashed; require the smoke line.
  log="run/$v/logs/latest.log"
  if [ -f "$log" ] && grep -q "SMOKE result: ALL PASSED" "$log"; then
    echo "PASS server $v"
  else
    echo "FAIL server $v (no SMOKE result: ALL PASSED in $log)"
    fail=1
    continue
  fi
  if [ "${SMOKE_CLIENT:-}" = "1" ]; then
    echo "==== client title $v ===="
    if ! ./gradlew --no-daemon :keystone-adapter-26x:runClient \
        -Pkeystone.headless=true -Pkeystone.clientSmokeTest=true \
        -Pkeystone.mc26.version="$v"; then
      echo "FAIL client title $v"
      fail=1
      continue
    fi
    echo "==== client world $v ===="
    if ! ./gradlew --no-daemon :keystone-adapter-26x:runClient \
        -Pkeystone.headless=true -Pkeystone.clientSmokeTest=true \
        -Pkeystone.clientWorld=true -Pkeystone.mc26.version="$v"; then
      echo "FAIL client world $v"
      fail=1
    fi
  fi
done
exit $fail
