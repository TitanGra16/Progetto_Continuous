-- Dati dimostrativi di booking_db (Issue #10), caricati SOLO con il profilo
-- Spring "demo" (application-demo.properties), mai nelle normali migrazioni.
--
-- È una migrazione "ripetibile" (prefisso R__): Flyway la riesegue soltanto se
-- il file cambia. Ogni INSERT controlla che il tracciato non esista già, così
-- una nuova esecuzione non crea duplicati e non modifica i dati inseriti dal gestore.
-- Il terzo tracciato è disattivato: non deve comparire nel catalogo (UE-01).

INSERT INTO tracciato (nome, descrizione, lunghezza_m, capienza_massima, attivo, data_creazione, data_modifica)
SELECT 'Circuito Gran Sasso',
       'Tracciato tecnico con curve strette e un lungo rettilineo, adatto a piloti esperti.',
       1200, 12, TRUE, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6)
WHERE NOT EXISTS (SELECT 1 FROM tracciato WHERE nome = 'Circuito Gran Sasso');

INSERT INTO tracciato (nome, descrizione, lunghezza_m, capienza_massima, attivo, data_creazione, data_modifica)
SELECT 'Pista Junior',
       'Percorso breve e scorrevole, pensato per principianti e famiglie.',
       450, 8, TRUE, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6)
WHERE NOT EXISTS (SELECT 1 FROM tracciato WHERE nome = 'Pista Junior');

INSERT INTO tracciato (nome, descrizione, lunghezza_m, capienza_massima, attivo, data_creazione, data_modifica)
SELECT 'Anello Storico',
       'Vecchio anello ovale, oggi chiuso per lavori di manutenzione.',
       800, 10, FALSE, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6)
WHERE NOT EXISTS (SELECT 1 FROM tracciato WHERE nome = 'Anello Storico');
