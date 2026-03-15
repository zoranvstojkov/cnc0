#!/bin/bash
# Build the project.

cd "$(dirname "$0")"

echo "Building..."
mvn package -q 2>&1
if [ $? -ne 0 ]; then
    echo "BUILD FAILED"
    exit 1
fi

echo "Build OK. Use the Restart button in the GUI or restart run.sh manually."
