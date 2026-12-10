#!/bin/bash
# Fails if any class in any module jar has a class-file major version above the maximum
# (61 = Java 17). Usage: check-bytecode-version.sh <directory-to-search> [max-major-version]
set -euo pipefail

SEARCH_DIR="${1:-.}"
MAX_MAJOR="${2:-61}"
FAILED=0
JAR_COUNT=0

WORK_DIR="$(mktemp -d)"
trap 'rm -rf "$WORK_DIR"' EXIT

while IFS= read -r -d '' JAR; do
  JAR_COUNT=$((JAR_COUNT + 1))
  rm -rf "${WORK_DIR:?}"/*
  unzip -q -o "$JAR" '*.class' -d "$WORK_DIR" 2>/dev/null || continue
  while IFS= read -r -d '' CLASS_FILE; do
    # Bytes 6 and 7 (zero-based) are the big-endian major version
    MAJOR=$(od -An -tu1 -j6 -N2 "$CLASS_FILE" | awk '{ print $1 * 256 + $2 }')
    if [ "$MAJOR" -gt "$MAX_MAJOR" ]; then
      echo "ERROR: ${JAR}: ${CLASS_FILE#"$WORK_DIR"/} has class-file major version ${MAJOR} (maximum ${MAX_MAJOR})"
      FAILED=1
    fi
  done < <(find "$WORK_DIR" -name '*.class' -print0)
done < <(find "$SEARCH_DIR" -path '*/target/*' -name 'schemacrawler-*.jar' \
  ! -name '*-sources.jar' ! -name '*-javadoc.jar' ! -name '*-tests.jar' -print0)

if [ "$JAR_COUNT" -eq 0 ]; then
  echo "ERROR: no module jars found under ${SEARCH_DIR}"
  exit 1
fi
if [ "$FAILED" -ne 0 ]; then
  exit 1
fi
echo "Checked ${JAR_COUNT} jars: all class files have a major version of at most ${MAX_MAJOR}"
