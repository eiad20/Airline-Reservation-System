#!/usr/bin/env bash
set -euo pipefail

# resolves repo root so data/*.csv and out/ always live in the project folder
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$SCRIPT_DIR"

# default javafx sdk path, can be overridden with JAVAFX_LIB=/path/to/javafx/lib ./run.sh
JAVAFX_LIB="${JAVAFX_LIB:-/home/kassab/javafx-sdk/lib}"

if [ ! -d "$JAVAFX_LIB" ]; then
    echo "javafx sdk not found at: $JAVAFX_LIB" >&2
    echo "set JAVAFX_LIB=/path/to/javafx-sdk/lib and try again" >&2
    exit 1
fi

# optional test runner: JAVAFX_LIB=/path/to/javafx/lib ./run.sh test
if [ "${1:-}" = "test" ]; then
    JAVAFX_LIB="$JAVAFX_LIB" "$SCRIPT_DIR/compile.sh" --tests
    case "$(uname -s)" in
        MINGW*|MSYS*|CYGWIN*) CP_SEP=';' ;;
        *) CP_SEP=':' ;;
    esac
    exec java \
        --module-path "$JAVAFX_LIB" \
        --add-modules javafx.controls,javafx.graphics,javafx.base \
        -jar lib/junit-platform-console-standalone-1.11.4.jar execute \
        --class-path "out${CP_SEP}out-test" \
        --scan-class-path \
        --details=summary
fi

# compile first if out/ has not been built yet
if [ ! -f "out/airline/Main.class" ]; then
    echo "compiled classes not found, running compile.sh first..."
    JAVAFX_LIB="$JAVAFX_LIB" "$SCRIPT_DIR/compile.sh"
fi

echo "launching airline reservation system..."
exec java \
    --module-path "$JAVAFX_LIB" \
    --add-modules javafx.controls,javafx.graphics,javafx.base \
    -cp out \
    airline.Main "$@"
