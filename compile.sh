#!/usr/bin/env bash
set -euo pipefail

# moves into the repo root so every path below stays relative to the project folder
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
    # jdk already bundles javafx (e.g. liberica full / zulu fx) so no module-path is needed
    :
else
    JAVAFX_LIB="$(find_javafx_lib || true)"
    if [ -z "$JAVAFX_LIB" ] || [ ! -d "$JAVAFX_LIB" ]; then
        echo "javafx sdk not found." >&2
        echo "put javafx-sdk in ./javafx-sdk (or ../javafx-sdk or ~/javafx-sdk), or run:" >&2
        echo "  JAVAFX_LIB=/path/to/javafx-sdk/lib ./compile.sh" >&2
        exit 1
    fi
    JFX_ARGS=(--module-path "$JAVAFX_LIB" --add-modules javafx.controls,javafx.graphics,javafx.base)
fi

echo "compiling airline reservation system..."
rm -rf out
mkdir -p out/airline/ui/resources out/airline/preview/resources

SRC_FILES=()
while IFS= read -r file; do
    SRC_FILES+=("$file")
done < <(find src -name '*.java')

javac ${JFX_ARGS[@]+"${JFX_ARGS[@]}"} -d out "${SRC_FILES[@]}"

# copy css, icons, and radar map resources so Main can load them from classpath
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
    TEST_FILES=()
    while IFS= read -r file; do
        TEST_FILES+=("$file")
    done < <(find test -name '*.java')

    javac ${JFX_ARGS[@]+"${JFX_ARGS[@]}"} \
        -cp "out${CP_SEP}lib/junit-platform-console-standalone-1.11.4.jar" \
        -d out-test \
        "${TEST_FILES[@]}"
fi

echo "compile done."
