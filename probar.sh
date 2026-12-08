#!/usr/bin/env sh
set -eu
BL_ROOT=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
exec sh "$BL_ROOT/construir.sh" --test
