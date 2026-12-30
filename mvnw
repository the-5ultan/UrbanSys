#!/usr/bin/env sh
set -eu
BASE_DIR=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
MAVEN_VERSION=3.9.9
CACHE_DIR="${HOME:-${USERPROFILE:-/tmp}}/.m2/wrapper/dists/apache-maven-${MAVEN_VERSION}"
if command -v mvn >/dev/null 2>&1; then exec mvn -f "$BASE_DIR/pom.xml" "$@"; fi
if [ ! -x "$CACHE_DIR/bin/mvn" ]; then
  mkdir -p "$CACHE_DIR"
  ARCHIVE="$CACHE_DIR/apache-maven-${MAVEN_VERSION}-bin.tar.gz"
  curl -fsSL "https://archive.apache.org/dist/maven/maven-3/${MAVEN_VERSION}/binaries/apache-maven-${MAVEN_VERSION}-bin.tar.gz" -o "$ARCHIVE"
  tar -xzf "$ARCHIVE" -C "$CACHE_DIR" --strip-components=1
  rm -f "$ARCHIVE"
fi
exec "$CACHE_DIR/bin/mvn" -f "$BASE_DIR/pom.xml" "$@"
