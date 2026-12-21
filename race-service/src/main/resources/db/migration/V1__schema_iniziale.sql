-- Schema iniziale di race_db (Issue #10), secondo docs/api.md.
-- Tutte le date sono in UTC.

-- gara_id è assegnato dal Booking Service (nessuna FK tra database).
-- La riga serve anche da lock locale per serializzare le iscrizioni concorrenti.
CREATE TABLE gara_riferimento (
    gara_id                      BIGINT UNSIGNED NOT NULL,
    data_pubblicazione_risultati DATETIME(6)     NULL,
    CONSTRAINT pk_gara_riferimento PRIMARY KEY (gara_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

-- utente_id è l'identificativo opaco dello User Service: nessuna FK tra database.
CREATE TABLE iscrizione (
    iscrizione_id  BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    gara_id        BIGINT UNSIGNED NOT NULL,
    utente_id      BIGINT UNSIGNED NOT NULL,
    stato          ENUM('CONFERMATA','ANNULLATA') NOT NULL,
    data_creazione DATETIME(6)     NOT NULL,
    data_modifica  DATETIME(6)     NOT NULL,
    CONSTRAINT pk_iscrizione PRIMARY KEY (iscrizione_id),
    CONSTRAINT uq_iscrizione_gara_utente UNIQUE (gara_id, utente_id),
    CONSTRAINT fk_iscrizione_gara FOREIGN KEY (gara_id)
        REFERENCES gara_riferimento (gara_id),
    INDEX ix_iscrizione_gara_stato (gara_id, stato)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

CREATE TABLE risultato (
    risultato_id      BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    iscrizione_id     BIGINT UNSIGNED NOT NULL,
    -- Miglior tempo in millisecondi.
    tempo_migliore_ms INT UNSIGNED    NOT NULL,
    data_creazione    DATETIME(6)     NOT NULL,
    data_modifica     DATETIME(6)     NOT NULL,
    CONSTRAINT pk_risultato PRIMARY KEY (risultato_id),
    CONSTRAINT uq_risultato_iscrizione UNIQUE (iscrizione_id),
    CONSTRAINT fk_risultato_iscrizione FOREIGN KEY (iscrizione_id)
        REFERENCES iscrizione (iscrizione_id),
    CONSTRAINT ck_risultato_tempo CHECK (tempo_migliore_ms > 0)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;
