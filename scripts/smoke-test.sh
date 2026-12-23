#!/usr/bin/env bash
# Controlla che Kart Play risponda. Va lanciato dopo "docker compose up -d --wait".
set -euo pipefail

controlla() {
    local nome="$1" url="$2" atteso="$3" risposta
    risposta=$(curl --fail --silent --show-error --max-time 10 "$url")
    if [[ "$risposta" != *"$atteso"* ]]; then
        echo "ERRORE - $nome: risposta inattesa da $url"
        exit 1
    fi
    echo "OK - $nome"
}

USER_URL="http://localhost:${USER_SERVICE_HOST_PORT:-8081}"

controlla "user-service" "$USER_URL/actuator/health" '"status":"UP"'
controlla "booking-service" "http://localhost:${BOOKING_SERVICE_HOST_PORT:-8082}/actuator/health" '"status":"UP"'
controlla "race-service" "http://localhost:${RACE_SERVICE_HOST_PORT:-8083}/actuator/health" '"status":"UP"'
controlla "frontend" "http://localhost:8080/" "Kart Play"

# Una chiamata vera: registra un cliente di prova, con un'email diversa ogni volta.
stato=$(curl --silent --show-error --max-time 10 --output /dev/null --write-out '%{http_code}' \
    --header 'Content-Type: application/json' \
    --data "{\"nome\":\"Smoke\",\"cognome\":\"Test\",\"email\":\"smoke-$(date +%s)-$RANDOM@example.com\",\"password\":\"password-di-prova\"}" \
    "$USER_URL/api/v1/autenticazione/registrazione")
if [[ "$stato" != 201 ]]; then
    echo "ERRORE - registrazione: atteso 201, ricevuto $stato"
    exit 1
fi
echo "OK - registrazione"
echo "Smoke test superato"
