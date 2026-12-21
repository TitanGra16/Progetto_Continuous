-- Schema iniziale di user_db (Issue #10), secondo docs/api.md.
-- Tutte le date sono in UTC.

CREATE TABLE utente (
    utente_id              BIGINT UNSIGNED  NOT NULL AUTO_INCREMENT,
    nome                   VARCHAR(100)     NOT NULL,
    cognome                VARCHAR(100)     NOT NULL,
    -- Il servizio salva l'email già normalizzata in minuscolo: il confronto
    -- binario rende l'unicità esatta, senza equivalenze di accenti o maiuscole.
    email                  VARCHAR(254)     COLLATE utf8mb4_bin NOT NULL,
    -- Solo l'hash BCrypt della password, mai la password in chiaro.
    hash_password          VARCHAR(255)     NOT NULL,
    -- La registrazione pubblica assegna CLIENTE; il GESTORE è predisposto dal sistema.
    ruolo                  ENUM('CLIENTE','GESTORE') NOT NULL,
    data_creazione         DATETIME(6)      NOT NULL,
    -- Sessione attiva (una sola per account): hash SHA-256 del token opaco e scadenza.
    hash_credenziale       BINARY(32)       NULL,
    data_scadenza_sessione DATETIME(6)      NULL,
    CONSTRAINT pk_utente PRIMARY KEY (utente_id),
    CONSTRAINT uq_utente_email UNIQUE (email),
    CONSTRAINT uq_utente_hash_credenziale UNIQUE (hash_credenziale),
    CONSTRAINT ck_utente_sessione CHECK (
        (hash_credenziale IS NULL AND data_scadenza_sessione IS NULL)
        OR (hash_credenziale IS NOT NULL AND data_scadenza_sessione IS NOT NULL)
    )
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;
