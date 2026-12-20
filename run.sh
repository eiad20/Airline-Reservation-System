#!/usr/bin/env bash
set -euo pipefail

# moves into the repo root so data/*.csv and out/ stay relative to the project folder
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$SCRIPT_DIR"

# looks for javafx lib in env vars, relative project folders, home dir, or common system paths
find_javafx_lib() {
    if [ -n "${JAVAFX_LIB:-}" ]; then
        printf '%s\n' "$JAVAFX_LIB"
        return 0
    fi
    if [ -n "${PATH_TO_FX:-}" ]; then
        printf '%s\n' "$PATH_TO_FX"
        return 0
    fi

    local candidates=(
        "./javafx-sdk/lib"
        ./javafx-sdk-*/lib
        "./lib/javafx-sdk/lib"
        ./lib/javafx-sdk-*/lib
        "../javafx-sdk/lib"
        ../javafx-sdk-*/lib
        "$HOME/javafx-sdk/lib"
        "$HOME"/javafx-sdk-*/lib
        "$HOME"/Downloads/javafx-sdk*/lib
        "/usr/share/openjfx/lib"
        "/usr/lib/jvm/javafx-sdk/lib"
        "/opt/javafx-sdk/lib"
        /opt/javafx-sdk-*/lib
        /c/javafx-sdk*/lib
    )

    local dir
    for dir in "${candidates[@]}"; do
        if [ -d "$dir" ] && [ -f "$dir/javafx.controls.jar" ]; then
            printf '%s\n' "$dir"
            return 0
        fi
    done
    return 1
}

JFX_ARGS=()
if java --list-modules 2>/dev/null | grep -q '^javafx\.controls@'; then
    # jdk already bundles javafx so no module-path is needed
    :
else
    JAVAFX_LIB="$(find_javafx_lib || true)"
    if [ -z "$JAVAFX_LIB" ] || [ ! -d "$JAVAFX_LIB" ]; then
        echo "javafx sdk not found." >&2
        echo "put javafx-sdk in ./javafx-sdk (or ../javafx-sdk or ~/javafx-sdk), or run:" >&2
        echo "  JAVAFX_LIB=/path/to/javafx-sdk/lib ./run.sh" >&2
        exit 1
    fi
    export JAVAFX_LIB
    JFX_ARGS=(--module-path "$JAVAFX_LIB" --add-modules javafx.controls,javafx.graphics,javafx.base)
fi

# optional test runner: ./run.sh test
if [ "${1:-}" = "test" ]; then
    ./compile.sh --tests
    case "$(uname -s)" in
        MINGW*|MSYS*|CYGWIN*) CP_SEP=';' ;;
        *) CP_SEP=':' ;;
    esac
    exec java ${JFX_ARGS[@]+"${JFX_ARGS[@]}"} \
        -jar lib/junit-platform-console-standalone-1.11.4.jar execute \
        --class-path "out${CP_SEP}out-test" \
        --scan-class-path \
        --details=summary
fi

# compile first if out/ has not been built yet
if [ ! -f "out/airline/Main.class" ]; then
    echo "compiled classes not found, running compile.sh first..."
    ./compile.sh
fi

echo "launching airline reservation system..."
exec java ${JFX_ARGS[@]+"${JFX_ARGS[@]}"} -cp out airline.Main "$@"
