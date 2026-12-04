#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
test_output="$(mktemp -d "${TMPDIR:-/tmp}/pelograph-tests.XXXXXX")"
trap 'rm -rf "$test_output"' EXIT
javac -d "$test_output" \
  app/src/main/java/com/pelograph/{Session,DirCon,RollingPower,LiveMetrics}.java \
  tests/{CoreTest,FeedProbe,ProtocolTest}.java
java -cp "$test_output" CoreTest
java -cp "$test_output" com.pelograph.ProtocolTest
