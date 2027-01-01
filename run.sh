#!/usr/bin/env bash
set -eu
cd "$(dirname "$0")"
mkdir -p out/main
find src/main/java -name '*.java' > out/main-sources.txt
javac --release 17 -encoding UTF-8 -d out/main @out/main-sources.txt
exec java -cp out/main dailytasks.Main
