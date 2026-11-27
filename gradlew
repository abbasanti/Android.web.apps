#!/usr/bin/env sh
set -eu

APP_HOME=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
GRADLE_VERSION="8.7"
GRADLE_ZIP_URL="https://services.gradle.org/distributions/gradle-${GRADLE_VERSION}-bin.zip"
DIST_DIR="${GRADLE_USER_HOME:-$HOME/.gradle}/wrapper/dists/gradle-${GRADLE_VERSION}-bin"
mkdir -p "$DIST_DIR"

GRADLE_BIN=$(find "$DIST_DIR" -maxdepth 3 -type f -path "*/bin/gradle" | head -n 1 || true)
if [ -z "$GRADLE_BIN" ]; then
  TMP_ZIP="$DIST_DIR/gradle-${GRADLE_VERSION}-bin.zip"
  echo "Downloading Gradle ${GRADLE_VERSION}..."
  curl -fsSL "$GRADLE_ZIP_URL" -o "$TMP_ZIP"
  unzip -qo "$TMP_ZIP" -d "$DIST_DIR"
  rm -f "$TMP_ZIP"
  GRADLE_BIN=$(find "$DIST_DIR" -maxdepth 3 -type f -path "*/bin/gradle" | head -n 1)
fi

chmod +x "$GRADLE_BIN"
exec "$GRADLE_BIN" -p "$APP_HOME" "$@"
