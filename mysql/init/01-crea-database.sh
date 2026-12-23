#!/bin/bash
# Inizializzazione MySQL per Kart Play (Issue #10).
#
# Crea tre database utf8mb4 e un utente per ciascun servizio,
# assegnando permessi esclusivamente sul database di competenza.
# Gli utenti possono gestire le tabelle per le migrazioni Flyway.
#
# Lo script legge nomi e credenziali dalle variabili d'ambiente.
# ATTENZIONE: viene eseguito solo alla prima creazione del volume MySQL.
# Per reinizializzare il database: docker compose down -v
#
# Il corpo è tra parentesi (subshell): se il file non è eseguibile, MySQL lo
# carica nel proprio script di avvio e "set -u" lo farebbe fallire.
(
set -euo pipefail

for variabile in MYSQL_ROOT_PASSWORD \
        USER_DB_USERNAME USER_DB_PASSWORD \
        BOOKING_DB_USERNAME BOOKING_DB_PASSWORD \
        RACE_DB_USERNAME RACE_DB_PASSWORD; do
    if [ -z "${!variabile:-}" ]; then
        echo "Variabile d'ambiente mancante: ${variabile} (vedere .env.example)" >&2
        exit 1
    fi
done

# Le password vengono inserite come stringhe SQL: l'apice singolo va raddoppiato.
sql_stringa() {
    printf "'%s'" "${1//\'/\'\'}"
}

crea_database() {
    local database="$1" utente="$2" password="$3"
    echo "Creazione del database ${database} e dell'utente ${utente}"
    mysql --protocol=socket -uroot -p"${MYSQL_ROOT_PASSWORD}" <<SQL
CREATE DATABASE IF NOT EXISTS \`${database}\`
    CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
CREATE USER IF NOT EXISTS $(sql_stringa "${utente}")@'%'
    IDENTIFIED BY $(sql_stringa "${password}");
GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER, DROP, INDEX, REFERENCES
    ON \`${database}\`.* TO $(sql_stringa "${utente}")@'%';
SQL
}

crea_database user_db    "${USER_DB_USERNAME}"    "${USER_DB_PASSWORD}"
crea_database booking_db "${BOOKING_DB_USERNAME}" "${BOOKING_DB_PASSWORD}"
crea_database race_db    "${RACE_DB_USERNAME}"    "${RACE_DB_PASSWORD}"

mysql --protocol=socket -uroot -p"${MYSQL_ROOT_PASSWORD}" -e "FLUSH PRIVILEGES;"
echo "Database e utenti di Kart Play pronti."
)
