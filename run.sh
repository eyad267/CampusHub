#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")/backend"
echo "Starting CampusHub..."
echo "Open http://localhost:8080 in your browser."
exec ./mvnw spring-boot:run
