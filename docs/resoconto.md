# Resoconto Sprint 1

## Funzionalita realizzate

- **Catalogo tracciati:** consultazione dei tracciati attivi e delle relative schede di dettaglio.
- **Account utenti:** registrazione e autenticazione.
- **Gestione tracciati:** creazione, modifica e disattivazione da parte del gestore.

## Verifica

Le funzionalita sono state verificate secondo i criteri del backlog. I test automatici hanno avuto esito positivo e sono state raccolte le evidenze della pipeline CI.

---

# Resoconto Sprint 2

## Funzionalità realizzate

- Configurazione delle sessioni.
- Consultazione delle disponibilità.
- Prenotazione e annullamento delle sessioni.
- Consultazione delle prenotazioni personali.
- Monitoraggio delle prenotazioni da parte del gestore.
- Creazione e consultazione delle gare.
- Integrazione del frontend.

## Verifica

Le funzionalità presenti su `Main` sono state verificate tramite la suite di test automatici e di integrazione su MySQL 8.4.13 (`./mvnw -T 3 test`), con esito positivo su tutti i moduli:

- `user-service`: 19 test superati (0 fallimenti, 0 errori).
- `booking-service`: 65 test superati (0 fallimenti, 0 errori), inclusi i 15 test di concorrenza sulle prenotazioni.
- `race-service`: 7 test superati (0 fallimenti, 0 errori).

Il collaudo manuale end-to-end tramite Docker Compose (comprensivo del monitoraggio prenotazioni del gestore, dopo il merge della PR per #30) è ancora da eseguire.

## Problemi riscontrati

È stato rilevato un test intermittente relativo al formato delle date in `SessioneControllerTests` (omissione dei secondi al minuto esatto). Il problema è stato corretto nella PR #70.

## Miglioramenti

Proseguire con lo sviluppo delle iscrizioni alle gare, la gestione dei risultati e delle classifiche.
