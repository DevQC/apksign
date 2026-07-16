#!/usr/bin/env sh
set -eu
cd "$(dirname "$0")/.."
JAR="protector-cli/build/libs/protector-cli-all.jar"
if [ ! -f "$JAR" ]; then
  sh ./gradlew :protector-cli:shadowJar
fi
exec java -jar "$JAR" "$@"
