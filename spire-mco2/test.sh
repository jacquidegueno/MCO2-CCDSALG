#!/usr/bin/env sh
cd "$(dirname "$0")" || exit 1
rm -rf out && mkdir out
javac -encoding UTF-8 -d out src/spire/*.java test/spire/SpireTest.java && java -cp out spire.SpireTest
