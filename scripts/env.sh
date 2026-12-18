#!/bin/sh
[ -n "${BASH_VERSION:-}" ] || exec bash "$0" "$@"
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
TOOLS="$ROOT/.tools"
ANDROID_JAR="$TOOLS/android-34.jar"
JSON_JAR="$TOOLS/json-20240303.jar"
JUNIT_CP="$TOOLS/junit-4.13.2.jar:$TOOLS/hamcrest-core-1.3.jar"
KTLINT_JAR="$TOOLS/ktlint-cli-1.5.0-all.jar"
KOTLINC_BIN="${KOTLINC:-$(command -v kotlinc || true)}"
if [ -n "$KOTLINC_BIN" ]; then
  KOTLIN_HOME_DIR="$(dirname "$(dirname "$(readlink -f "$KOTLINC_BIN")")")"
else
  KOTLIN_HOME_DIR=""
fi
if [ -n "$KOTLIN_HOME_DIR" ] && [ -f "$KOTLIN_HOME_DIR/lib/kotlin-stdlib.jar" ]; then
  KSTD="$KOTLIN_HOME_DIR/lib/kotlin-stdlib.jar"
else
  KSTD="/data/data/com.termux/files/usr/opt/kotlin/lib/kotlin-stdlib.jar"
fi
KOTLIN_OPTS=(-jvm-target 1.8 -nowarn)
