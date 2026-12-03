#!/usr/bin/env bash
# ---------------------------------------------------------------------------
# Packages the application for Linux.
#
#   scripts/package-linux.sh          portable folder: dist/MicroPythonTester
#   scripts/package-linux.sh deb      Debian/Ubuntu package: dist/micropythontester_<version>_amd64.deb
#
# Both bundle their own Java runtime, so the target computer does not need Java.
#
# Requirements: JDK 21 or newer (JAVA_HOME set, or jpackage on the PATH).
# The "deb" target also needs: sudo apt install fakeroot binutils
# ---------------------------------------------------------------------------
set -euo pipefail
cd "$(dirname "$0")/.."

APP_NAME="MicroPythonTester"
APP_VERSION="0.1.0"
MAIN_JAR="micropython-tester-${APP_VERSION}.jar"
MAIN_CLASS="dev.mpytester.Launcher"
# The parts of the JDK the application needs at run time.
MODULES="java.base,java.desktop,java.logging,java.naming,java.net.http,java.xml,jdk.crypto.ec,jdk.unsupported"

TARGET="${1:-app-image}"
JPACKAGE="${JAVA_HOME:+$JAVA_HOME/bin/}jpackage"

echo "[1/2] Building and testing the project..."
./mvnw -q clean package

echo "[2/2] Creating the ${TARGET} package..."
mkdir -p dist

# target/dist holds the application jar plus every dependency (see pom.xml).
COMMON_OPTIONS=(
    --name "$APP_NAME"
    --app-version "$APP_VERSION"
    --description "Flash and test MicroPython boards"
    --input target/dist
    --main-jar "$MAIN_JAR"
    --main-class "$MAIN_CLASS"
    --add-modules "$MODULES"
    --dest dist
)

case "$TARGET" in
    app-image)
        rm -rf "dist/$APP_NAME"
        "$JPACKAGE" --type app-image "${COMMON_OPTIONS[@]}"
        echo "Done: dist/$APP_NAME/bin/$APP_NAME"
        ;;
    deb)
        # --linux-shortcut adds the application to the desktop's application menu.
        "$JPACKAGE" --type deb "${COMMON_OPTIONS[@]}" \
            --linux-shortcut \
            --linux-menu-group "Development" \
            --linux-app-category "devel"
        echo "Done: $(ls dist/*.deb)"
        echo "Install it with: sudo apt install ./$(ls dist/*.deb)"
        ;;
    *)
        echo "Unknown target '$TARGET'. Use 'app-image' or 'deb'." >&2
        exit 1
        ;;
esac
