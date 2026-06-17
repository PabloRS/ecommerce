#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")/.."

mkdir -p data

echo "Starting E-Commerce application..."
./mvnw spring-boot:run
