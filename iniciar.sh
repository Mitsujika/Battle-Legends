#!/usr/bin/env sh
set -eu
BL_ROOT=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
BL_JAVA=java
if [ -n "${JAVA_HOME:-}" ] && [ -x "$JAVA_HOME/bin/java" ]; then
    BL_JAVA="$JAVA_HOME/bin/java"
fi
if [ ! -f "$BL_ROOT/ejecutable/BattleLegends.jar" ]; then
    printf '%s\n' 'No se encuentra el ejecutable. Ejecuta construir.sh para generarlo.' >&2
    exit 1
fi
cd "$BL_ROOT"
exec "$BL_JAVA" -jar "$BL_ROOT/ejecutable/BattleLegends.jar" "$@"
