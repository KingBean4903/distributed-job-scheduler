
#!/usr/bin/env bash

set -e

COMPOSE="docker compose -f docker-compose.yml"

cleanup() {
    echo "Cleaning up test infrastructure..."
    $COMPOSE down --volumes --remove-orphans
}

trap cleanup EXIT

echo "Starting test infrastructure..."
$COMPOSE up -d --wait

echo "Running integration tests..."
./mvnw verify
