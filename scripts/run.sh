#!/usr/bin/env bash
# Starts the application from the sources (development mode).
set -euo pipefail
cd "$(dirname "$0")/.."
./mvnw -q javafx:run
