#!/usr/bin/env bash
# Single quality gate used by developers, hooks, and CI. Claude Code and Codex both run this.
set -euo pipefail
cd "$(dirname "$0")/.."
./gradlew --console=plain clean build
