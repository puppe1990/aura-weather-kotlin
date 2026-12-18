#!/data/data/com.termux/files/usr/bin/bash
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
TOOLS="$ROOT/.tools"
ANDROID_JAR="$TOOLS/android-34.jar"
JSON_JAR="$TOOLS/json-20240303.jar"
JUNIT_CP="$TOOLS/junit-4.13.2.jar:$TOOLS/hamcrest-core-1.3.jar"
KSTD=/data/data/com.termux/files/usr/opt/kotlin/lib/kotlin-stdlib.jar
KOTLIN_OPTS=(-jvm-target 1.8 -nowarn)
