#!/bin/sh
# Keystone dedicated server. Needs Java 25 on PATH (or set JAVA=/path/to/java).
cd "$(dirname "$0")"
JAVA=${JAVA:-java}
"$JAVA" -jar keystone-installer.jar --server --dir . --if-missing || exit 1
exec "$JAVA" @.keystone/server.args nogui "$@"
