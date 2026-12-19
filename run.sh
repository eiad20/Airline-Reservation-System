#!/usr/bin/env bash
# Builds and runs without Maven. Usage: PATH_TO_FX=/path/to/javafx-sdk/lib ./run.sh [test]
# WITH_STUBS=1 adds the local stubs/ folder while M3 and the M2 storage classes are not merged.
set -e
FX="${PATH_TO_FX:-/usr/share/openjfx/lib}"
SRC="src"; [ "$WITH_STUBS" = "1" ] && SRC="src stubs"
rm -rf out && mkdir out
javac -nowarn -d out --module-path "$FX" --add-modules javafx.controls $(find $SRC -name '*.java')
for r in preview ui; do mkdir -p out/airline/$r; cp -r src/airline/$r/resources out/airline/$r/ 2>/dev/null || true; done
if [ "$1" = "test" ]; then
  JU=lib/junit-platform-console-standalone-1.11.4.jar
  rm -rf out-test && mkdir out-test
  javac -nowarn -d out-test -cp out:$JU --module-path "$FX" --add-modules javafx.controls $(find test -name '*.java')
  java --module-path "$FX" --add-modules javafx.controls -jar $JU execute -cp out:out-test --scan-classpath out-test
else
  java --module-path "$FX" --add-modules javafx.controls -cp out airline.Main
fi
