#!/usr/bin/env sh
set -eu
cd "$(dirname "$0")/.."
sh ./gradlew clean test shadowJar
