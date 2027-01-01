#!/usr/bin/env bash
set -eu
cd "$(dirname "$0")"
mkdir -p out/test
find src/main/java src/test/java -name '*.java' > out/test-sources.txt
javac --release 17 -encoding UTF-8 -d out/test @out/test-sources.txt
java -cp out/test dailytasks.AcceptanceTest
java -cp out/test dailytasks.EdgeCaseTest
