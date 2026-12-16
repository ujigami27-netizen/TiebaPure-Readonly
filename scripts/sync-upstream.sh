#!/usr/bin/env bash
set -euo pipefail

# Standard low-conflict upstream sync script for TiebaPeace (贴吧Peace)
# Tracks https://github.com/infinityf4p/TiebaPure-Android.git

UPSTREAM_URL="https://github.com/infinityf4p/TiebaPure-Android.git"

if ! git remote get-url upstream >/dev/null 2>&1; then
  git remote add upstream "$UPSTREAM_URL"
fi

echo "[1/4] Fetching upstream/main..."
git fetch upstream main --tags

echo "[2/4] Showing new upstream commits..."
git log --oneline HEAD..upstream/main

echo "[3/4] Merging upstream/main (no-ff)..."
git merge --no-ff upstream/main -m "chore(upstream): sync infinityf4p/TiebaPure-Android"

echo "[4/4] Running verification suite..."
./gradlew test lintRelease --no-daemon

echo "Upstream sync complete. Review PeaceConfig.kt, ReadOnlyTiebaWriteService.kt, and TiebaPureApp.kt if any new write/share entry points were added upstream."
