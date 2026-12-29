# Resoconto Sprint 1

## Funzionalità realizzate

- **Catalogo tracciati:** consultazione dei tracciati attivi e delle relative schede di dettaglio.
- **Account utenti:** registrazione e autenticazione.
- **Gestione tracciati:** creazione, modifica e disattivazione da parte del gestore.

## Verifica

Le funzionalita sono state verificate secondo i criteri del backlog. I test automatici hanno avuto esito positivo e sono state raccolte le evidenze della pipeline CI.

## Metriche

| Metrica | Risultato |
| --- | ---: |
| Capacità prevista | 25 SP |
| Story Point pianificati | 21 |
| Story Point completati | 21 |
| Attività pianificate e aggiunte durante lo sprint | 17 |
| Attività completate alla chiusura | 17 |

Durante lo sprint abbiamo aggiunto due attività dedicate
alla revisione dei test e alla riduzione dei tempi della CI.

Le ultime attività dello sprint sono state chiuse
il 27 dicembre 2026.

## Miglioramenti

Abbiamo deciso di coordinare meglio le modifiche
che riguardano più microservizi e di controllare
le dipendenze tra le attività prima di iniziare
lo sviluppo.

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

Abbiamo verificato le funzionalità dello Sprint 2 tramite i test automatici eseguiti dalla pipeline GitHub Actions. Nell'esecuzione successiva al merge della PR #76 sono stati superati tutti i 95 test.

| Microservizio | Test eseguiti | Fallimenti | Errori |
| --- | ---: | ---: | ---: |
| User Service | 19 | 0 | 0 |
| Booking Service | 69 | 0 | 0 |
| Race Service | 7 | 0 | 0 |
| Totale | 95 | 0 | 0 |

Tra i test del Booking Service sono presenti anche 15 esecuzioni dedicate alla concorrenza sulle prenotazioni.

[Risultati della pipeline](https://github.com/TitanGra16/Progetto_Continuous/actions/runs/52596332515)

Il collaudo manuale end-to-end tramite Docker Compose (comprensivo del monitoraggio prenotazioni del gestore, dopo il merge della PR per #30) è ancora da eseguire.

## Metriche

| Metrica | Risultato |
| --- | ---: |
| Capacità prevista | 30 SP |
| Story Point pianificati | 29 |
| Story Point completati alla chiusura | 29 |
| Attività pianificate | 13 |
| Attività completate alla chiusura | 13 |
| Pipeline considerate su Main | 14 |
| Pipeline riuscite | 13 |
| Pipeline fallite | 1 |

La finestra prevista per lo Sprint 2 terminava
il 28 dicembre 2026.

Le ultime attività sono state completate il 29 dicembre.

Per le metriche della CI abbiamo considerato le esecuzioni
su Main successive alle PR #45, #46, #47, #51, #54,
#55, #68, #70, #71, #72, #73, #74, #75 e #76.

## Problemi riscontrati

È stato rilevato un test intermittente relativo al formato delle date in `SessioneControllerTests` (omissione dei secondi al minuto esatto). Il problema è stato corretto nella PR #70.

## Miglioramenti

Proseguire con lo sviluppo delle iscrizioni alle gare, la gestione dei risultati e delle classifiche.

## Esempio di errore individuato dalla CI

Dopo il merge della PR #68, la pipeline ha segnalato
un errore nei test del Booking Service.

[Pipeline fallita](https://github.com/TitanGra16/Progetto_Continuous/actions/runs/52524641728)

```text
[ERROR] Tests run: 9, Failures: 1, Errors: 0, Skipped: 0
```

Il test interessato era:

```text
gestoreConsultaSessioniFutureConDisponibilita
```

Il problema riguardava il confronto tra due date.
In alcuni casi i secondi pari a zero venivano omessi
nella costruzione del valore atteso dal test.

Abbiamo aperto la Issue #69 e corretto il problema
nella [PR #70](https://github.com/TitanGra16/Progetto_Continuous/pull/70).

Dopo la correzione abbiamo verificato nuovamente
il risultato della pipeline.

[Pipeline successiva](https://github.com/TitanGra16/Progetto_Continuous/actions/runs/52527256328)

```text
[INFO] Tests run: 9, Failures: 0, Errors: 0, Skipped: 0
```

Questo caso ci ha permesso di individuare un problema
che durante alcune esecuzioni in locale non si presentava.

## Verifica dell'avvio dei servizi

Nella pipeline successiva alla PR #76 sono stati
superati anche gli smoke test.

[Pipeline GitHub Actions](https://github.com/TitanGra16/Progetto_Continuous/actions/runs/52596332515)

```text
OK - user-service
OK - booking-service
OK - race-service
OK - frontend
OK - registrazione
```

Questi controlli verificano che i servizi rispondano
correttamente dopo l'avvio dei container e che sia
possibile registrare un cliente.
