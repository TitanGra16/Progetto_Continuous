-- Schema iniziale di booking_db (Issue #10), secondo docs/api.md.
-- Tutte le date sono in UTC. Le FK sono tutte interne a booking_db e, senza
-- ON DELETE, rifiutano la cancellazione delle righe ancora referenziate.

CREATE TABLE tracciato (
    tracciato_id     BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    nome             VARCHAR(150)    NOT NULL,
    descrizione      TEXT            NOT NULL,
    lunghezza_m      INT UNSIGNED    NOT NULL,
    capienza_massima INT UNSIGNED    NOT NULL,
    -- Il tracciato non si cancella: si disattiva, conservando lo storico.
    attivo           BOOLEAN         NOT NULL DEFAULT TRUE,
    data_creazione   DATETIME(6)     NOT NULL,
    data_modifica    DATETIME(6)     NOT NULL,
    CONSTRAINT pk_tracciato PRIMARY KEY (tracciato_id),
    CONSTRAINT ck_tracciato_lunghezza CHECK (lunghezza_m > 0),
    CONSTRAINT ck_tracciato_capienza CHECK (capienza_massima > 0)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

-- Ogni intervallo occupato di un tracciato, da una sessione o da una gara:
-- è la tabella comune usata per impedire le sovrapposizioni.
CREATE TABLE occupazione_tracciato (
    occupazione_id     BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    tracciato_id       BIGINT UNSIGNED NOT NULL,
    tipo_occupazione   ENUM('SESSIONE','GARA') NOT NULL,
    data_ora_inizio    DATETIME(6)     NOT NULL,
    data_ora_fine      DATETIME(6)     NOT NULL,
    -- Il limite rispetto al tracciato è verificato dal servizio nella transazione.
    capienza_richiesta INT UNSIGNED    NOT NULL,
    CONSTRAINT pk_occupazione_tracciato PRIMARY KEY (occupazione_id),
    CONSTRAINT fk_occupazione_tracciato FOREIGN KEY (tracciato_id)
        REFERENCES tracciato (tracciato_id),
    CONSTRAINT ck_occupazione_intervallo CHECK (data_ora_fine > data_ora_inizio),
    CONSTRAINT ck_occupazione_capienza CHECK (capienza_richiesta > 0),
    INDEX ix_occupazione_tracciato_intervallo (tracciato_id, data_ora_inizio, data_ora_fine)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

-- Il servizio garantisce che l'occupazione collegata sia di tipo SESSIONE.
CREATE TABLE sessione (
    sessione_id    BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    occupazione_id BIGINT UNSIGNED NOT NULL,
    data_creazione DATETIME(6)     NOT NULL,
    CONSTRAINT pk_sessione PRIMARY KEY (sessione_id),
    CONSTRAINT uq_sessione_occupazione UNIQUE (occupazione_id),
    CONSTRAINT fk_sessione_occupazione FOREIGN KEY (occupazione_id)
        REFERENCES occupazione_tracciato (occupazione_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

-- Il servizio garantisce che l'occupazione collegata sia di tipo GARA.
CREATE TABLE gara (
    gara_id        BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    nome           VARCHAR(150)    NOT NULL,
    occupazione_id BIGINT UNSIGNED NOT NULL,
    data_creazione DATETIME(6)     NOT NULL,
    data_modifica  DATETIME(6)     NOT NULL,
    CONSTRAINT pk_gara PRIMARY KEY (gara_id),
    CONSTRAINT uq_gara_occupazione UNIQUE (occupazione_id),
    CONSTRAINT fk_gara_occupazione FOREIGN KEY (occupazione_id)
        REFERENCES occupazione_tracciato (occupazione_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

-- utente_id è l'identificativo opaco dello User Service: nessuna FK tra database.
CREATE TABLE prenotazione (
    prenotazione_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    sessione_id     BIGINT UNSIGNED NOT NULL,
    utente_id       BIGINT UNSIGNED NOT NULL,
    stato           ENUM('CONFERMATA','ANNULLATA') NOT NULL,
    data_creazione  DATETIME(6)     NOT NULL,
    data_modifica   DATETIME(6)     NOT NULL,
    CONSTRAINT pk_prenotazione PRIMARY KEY (prenotazione_id),
    CONSTRAINT uq_prenotazione_sessione_utente UNIQUE (sessione_id, utente_id),
    CONSTRAINT fk_prenotazione_sessione FOREIGN KEY (sessione_id)
        REFERENCES sessione (sessione_id),
    INDEX ix_prenotazione_sessione_stato (sessione_id, stato)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;
