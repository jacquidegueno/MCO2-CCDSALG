#!/usr/bin/env sh
# Compile and run. Any options are passed to the program, e.g.  ./run.sh --seed 7
cd "$(dirname "$0")" || exit 1
rm -rf out && mkdir out
javac -encoding UTF-8 -d out src/spire/*.java && java -cp out spire.Main "$@"
