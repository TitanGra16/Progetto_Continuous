#!/usr/bin/env bash
set -euo pipefail

BASE_URL="${1:-http://localhost:8080}"
echo "Controllo ${BASE_URL}/health ..."
result=$(curl --fail --silent --show-error "${BASE_URL}/health")
if [[ "$result" != "OK" ]]; then
  echo "Risposta inattesa: $result"
  exit 1
fi
echo 'OK - demo raggiungibile'
