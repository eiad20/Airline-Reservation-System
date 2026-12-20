#!/usr/bin/env bash
set -euo pipefail

# resolves repo root so the script works from any directory
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$SCRIPT_DIR"

# default javafx sdk path, can be overridden with JAVAFX_LIB=/path/to/javafx/lib ./compile.sh
JAVAFX_LIB="${JAVAFX_LIB:-/home/kassab/javafx-sdk/lib}"

if [ ! -d "$JAVAFX_LIB" ]; then
    echo "javafx sdk not found at: $JAVAFX_LIB" >&2
    echo "set JAVAFX_LIB=/path/to/javafx-sdk/lib and try again" >&2
    exit 1
fi

echo "compiling airline reservation system..."
rm -rf out
mkdir -p out/airline/ui/resources out/airline/preview/resources

javac \
    --module-path "$JAVAFX_LIB" \
    --add-modules javafx.controls,javafx.graphics,javafx.base \
    -d out \
    $(find src -name '*.java')

# copy css and radar map resources so Main can load them from classpath
cp -r src/airline/ui/resources/* out/airline/ui/resources/
cp -r src/airline/preview/resources/* out/airline/preview/resources/

# optional: pass --tests to compile tests as well
if [ "${1:-}" = "--tests" ]; then
    echo "compiling tests..."
    rm -rf out-test
    mkdir -p out-test
    case "$(uname -s)" in
        MINGW*|MSYS*|CYGWIN*) CP_SEP=';' ;;
        *) CP_SEP=':' ;;
    esac
    javac \
        --module-path "$JAVAFX_LIB" \
        --add-modules javafx.controls,javafx.graphics,javafx.base \
        -cp "out${CP_SEP}lib/junit-platform-console-standalone-1.11.4.jar" \
        -d out-test \
        $(find test -name '*.java')
fi

echo "compile done."
