#!/usr/bin/env sh
set -eu
BL_ROOT=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
BL_JAVA=java
if [ -n "${JAVA_HOME:-}" ] && [ -x "$JAVA_HOME/bin/java" ]; then
    BL_JAVA="$JAVA_HOME/bin/java"
fi
cd "$BL_ROOT"
exec "$BL_JAVA" tools/ConstruirProyecto.java "$@"
