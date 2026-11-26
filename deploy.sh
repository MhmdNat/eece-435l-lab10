#!/bin/sh
# Simple local deployment script for the Python app.
# Copies the application into a versioned release directory, points a
# "current" symlink at it, and runs a smoke test against the deployed copy.
set -eu

DEPLOY_ROOT="${DEPLOY_ROOT:-$HOME/deployments/python-app}"
RELEASE="${BUILD_NUMBER:-manual-$(date +%Y%m%d%H%M%S)}"
RELEASE_DIR="$DEPLOY_ROOT/releases/$RELEASE"

echo "Deploying release $RELEASE to $RELEASE_DIR"
mkdir -p "$RELEASE_DIR"
cp app.py requirements.txt "$RELEASE_DIR/"

ln -sfn "$RELEASE_DIR" "$DEPLOY_ROOT/current"
echo "current -> $(readlink "$DEPLOY_ROOT/current")"

echo "Running smoke test on deployed app..."
OUTPUT=$(python "$DEPLOY_ROOT/current/app.py")
echo "App output: $OUTPUT"
if [ "$OUTPUT" != "Hello, World from Muhammad Al Natour!" ]; then
    echo "Smoke test FAILED" >&2
    exit 1
fi

# keep only the 5 most recent releases
ls -1dt "$DEPLOY_ROOT"/releases/* | tail -n +6 | xargs -r rm -rf
echo "Deployment successful."
