# Dati e contratti REST

## Stato del documento

Questa sezione definisce il modello dati proposto per Kart Play.

Scelte concordate finora:

- Una sola istanza MySQL ospita tre database distinti: `user_db`,
  `booking_db` e `race_db`.
- Ogni microservizio accede in lettura e scrittura soltanto al proprio
  database. I riferimenti tra servizi sono identificativi opachi, senza
  chiavi esterne tra database.
- Gli annullamenti aggiornano lo stato della prenotazione o iscrizione
  esistente. Una nuova conferma riattiva la stessa riga; non è richiesto
  conservare lo storico dei tentativi di annullamento.
- Le credenziali di accesso sono opache, scadono dopo otto ore e vengono
  revocate al logout. Per semplicità è attiva una sola sessione per account;
  hash e scadenza sono conservati nella riga `utente`.
- Ogni servizio usa credenziali MySQL con accesso limitato al proprio
  database, anche se i tre database risiedono sulla stessa istanza.

## Convenzioni comuni

- Le chiavi primarie locali sono `BIGINT UNSIGNED AUTO_INCREMENT`.
- Un identificativo appartenente a un altro servizio viene memorizzato come
  `BIGINT UNSIGNED`, ma non come chiave esterna.
- Date e orari sono memorizzati in UTC con `DATETIME(6)`.
- Gli intervalli sono rappresentati da `data_ora_inizio` e `data_ora_fine`;
  la durata si ricava dalla loro differenza.
- I nomi delle tabelle e delle colonne sono in italiano e `snake_case`.
- I tracciati non vengono eliminati fisicamente: il flag `attivo` permette di
  preservare i riferimenti e lo storico.

Il database dovrebbe usare MySQL 8.0.16 o successivo, così i vincoli `CHECK`
sono applicati dal database. I servizi devono comunque validare i dati in
ingresso e verificare i vincoli che coinvolgono più righe o database.

## Database `user_db` — User Service

### `utente`

| Colonna | Tipo | Vincoli e significato |
| --- | --- | --- |
| `utente_id` | `BIGINT UNSIGNED` | PK, generata dal servizio. |
| `nome` | `VARCHAR(100)` | NOT NULL. |
| `cognome` | `VARCHAR(100)` | NOT NULL. |
| `email` | `VARCHAR(254)` | NOT NULL, univoca dopo normalizzazione in minuscolo. |
| `hash_password` | `VARCHAR(255)` | NOT NULL; contiene esclusivamente l'hash della password. |
| `ruolo` | `ENUM('CLIENTE','GESTORE')` | NOT NULL; la registrazione pubblica assegna `CLIENTE`. |
| `data_creazione` | `DATETIME(6)` | NOT NULL. |
| `hash_credenziale` | `BINARY(32)` | NULL se non esiste una sessione attiva; altrimenti hash SHA-256 della credenziale casuale. |
| `data_scadenza_sessione` | `DATETIME(6)` | NULL senza sessione attiva; altrimenti otto ore dopo l'accesso. |

Il ruolo è un valore singolo perché il dominio prevede soltanto cliente e
gestore e non richiede ruoli multipli. L'account `GESTORE` viene predisposto
dal sistema, non scelto dall'utente in fase di registrazione.

Vincoli e indici aggiuntivi:

- `UNIQUE (hash_credenziale)`; i valori `NULL` sono ammessi per gli account
  senza sessione attiva.
- Un `CHECK` richiede che `hash_credenziale` e `data_scadenza_sessione` siano
  entrambi `NULL` oppure entrambi valorizzati.

Ogni account può avere una sola sessione attiva. Un nuovo accesso sostituisce
l'hash e la scadenza precedenti; il logout li imposta entrambi a `NULL`.
L'account conserva soltanto l'hash della credenziale, mai il valore inviato al
client.

## Database `booking_db` — Booking Service

### `tracciato`

| Colonna | Tipo | Vincoli e significato |
| --- | --- | --- |
| `tracciato_id` | `BIGINT UNSIGNED` | PK, generata dal servizio. |
| `nome` | `VARCHAR(150)` | NOT NULL. |
| `descrizione` | `TEXT` | NOT NULL. |
| `lunghezza_m` | `INT UNSIGNED` | NOT NULL, maggiore di zero. |
| `capienza_massima` | `INT UNSIGNED` | NOT NULL, maggiore di zero. |
| `attivo` | `BOOLEAN` | NOT NULL, predefinito `TRUE`. |
| `data_creazione` | `DATETIME(6)` | NOT NULL. |
| `data_modifica` | `DATETIME(6)` | NOT NULL. |

Non si impone l'unicità del nome: i requisiti non stabiliscono che nomi
uguali siano vietati.

### `occupazione_tracciato`

Registra ogni intervallo occupato di un tracciato, sia da una sessione sia da
una gara. È la tabella comune usata per impedire sovrapposizioni.

| Colonna | Tipo | Vincoli e significato |
| --- | --- | --- |
| `occupazione_id` | `BIGINT UNSIGNED` | PK, generata dal servizio. |
| `tracciato_id` | `BIGINT UNSIGNED` | NOT NULL, FK verso `tracciato.tracciato_id`. |
| `tipo_occupazione` | `ENUM('SESSIONE','GARA')` | NOT NULL. |
| `data_ora_inizio` | `DATETIME(6)` | NOT NULL, in UTC. |
| `data_ora_fine` | `DATETIME(6)` | NOT NULL, successiva a `data_ora_inizio`. |
| `capienza_richiesta` | `INT UNSIGNED` | NOT NULL, maggiore di zero e non superiore a `tracciato.capienza_massima`. |
| `chiave_prenotazione` | `CHAR(36)` | NULL per le sessioni; per le gare contiene una chiave UUID stabile fornita dal Race Service per rendere idempotente la richiesta di riserva. |

Vincoli:

- `CHECK (data_ora_fine > data_ora_inizio)`.
- `CHECK (capienza_richiesta > 0)`.
- Un `CHECK` richiede `chiave_prenotazione IS NOT NULL` per
  `tipo_occupazione = 'GARA'` e `chiave_prenotazione IS NULL` per
  `tipo_occupazione = 'SESSIONE'`.
- FK `tracciato_id` verso `tracciato.tracciato_id`; la cancellazione del
  tracciato è rifiutata se esistono occupazioni associate.
- Indice su `(tracciato_id, data_ora_inizio, data_ora_fine)` per verificare la
  disponibilità e trovare gli utilizzi futuri.
- `UNIQUE (tipo_occupazione, chiave_prenotazione)` impedisce di creare due
  occupazioni gara per la stessa richiesta ripetuta. Le righe di tipo
  `SESSIONE` hanno `chiave_prenotazione = NULL`.

Per una sessione, `sessione.occupazione_id` collega l'occupazione alla
relativa sessione. Per una gara, `chiave_prenotazione` identifica la richiesta
del Race Service, senza essere una chiave esterna. Il Race Service conserva
l'identificativo restituito in `gara.occupazione_tracciato_id`.
`capienza_richiesta` è una copia operativa usata dal Booking Service per
verificare la capienza del tracciato anche per le gare e per rifiutare una
futura riduzione della capienza sotto quella delle occupazioni già
programmate.

### `sessione`

| Colonna | Tipo | Vincoli e significato |
| --- | --- | --- |
| `sessione_id` | `BIGINT UNSIGNED` | PK, generata dal servizio. |
| `occupazione_id` | `BIGINT UNSIGNED` | NOT NULL, FK univoca verso `occupazione_tracciato.occupazione_id`. |
| `data_creazione` | `DATETIME(6)` | NOT NULL. |

Il servizio garantisce che l'occupazione collegata abbia
`occupazione_tracciato.tipo_occupazione = 'SESSIONE'`. Orario, tracciato e
capienza si leggono da `occupazione_tracciato`.

### `prenotazione`

| Colonna | Tipo | Vincoli e significato |
| --- | --- | --- |
| `prenotazione_id` | `BIGINT UNSIGNED` | PK, generata dal servizio. |
| `sessione_id` | `BIGINT UNSIGNED` | NOT NULL, FK verso `sessione.sessione_id`. |
| `utente_id` | `BIGINT UNSIGNED` | NOT NULL, identificativo opaco assegnato dallo User Service; nessuna FK tra database. |
| `stato` | `ENUM('CONFERMATA','ANNULLATA')` | NOT NULL. |
| `data_creazione` | `DATETIME(6)` | NOT NULL. |
| `data_modifica` | `DATETIME(6)` | NOT NULL. |

`UNIQUE (sessione_id, utente_id)` garantisce al massimo una riga per cliente
e sessione. Dopo un annullamento, una nuova prenotazione aggiorna la stessa
riga a `CONFERMATA`, se la sessione non è iniziata e c'è disponibilità.
L'indice `(sessione_id, stato)` supporta il conteggio dei posti occupati.

## Database `race_db` — Race Service

### `gara`

| Colonna | Tipo | Vincoli e significato |
| --- | --- | --- |
| `gara_id` | `BIGINT UNSIGNED` | PK, generata dal servizio. |
| `nome` | `VARCHAR(150)` | NOT NULL. |
| `tracciato_id` | `BIGINT UNSIGNED` | NOT NULL, identificativo opaco del tracciato nel Booking Service; nessuna FK tra database. |
| `occupazione_tracciato_id` | `BIGINT UNSIGNED` | NULL finché l'occupazione non è confermata; univoco quando valorizzato. |
| `chiave_prenotazione` | `CHAR(36)` | NOT NULL, UUID stabile usato per creare o aggiornare la riserva nel Booking Service. |
| `data_ora_inizio` | `DATETIME(6)` | NOT NULL, in UTC. |
| `data_ora_fine` | `DATETIME(6)` | NOT NULL, successiva a `data_ora_inizio`. |
| `capienza_massima` | `INT UNSIGNED` | NOT NULL, maggiore di zero e non superiore alla capienza del tracciato. |
| `stato_pianificazione` | `ENUM('IN_ATTESA','PROGRAMMATA','RIFIUTATA')` | NOT NULL; stato tecnico della coordinazione con Booking Service. |
| `numero_tentativi` | `INT UNSIGNED` | NOT NULL, predefinito `0`; numero di tentativi di riserva. |
| `data_prossimo_tentativo` | `DATETIME(6)` | NULL per gare programmate o rifiutate; valorizzata per le gare in attesa. |
| `motivo_rifiuto` | `VARCHAR(50)` | NULL salvo rifiuto definitivo; contiene il codice della regola non rispettata. |
| `data_pubblicazione_risultati` | `DATETIME(6)` | NULL finché i risultati non sono pubblicati. |
| `data_creazione` | `DATETIME(6)` | NOT NULL. |
| `data_modifica` | `DATETIME(6)` | NOT NULL. |

Il Race Service è proprietario dei dati della gara. Tracciato e occupazione
sono riferimenti a dati del Booking Service, non chiavi esterne. L'intervallo
è memorizzato anche nel Race Service per consultare le gare senza query
dirette al database Booking; le due copie devono essere aggiornate insieme
tramite il flusso REST concordato. La gara viene registrata prima come
`IN_ATTESA`, con una chiave di prenotazione stabile; solo dopo la conferma
dello slot passa a `PROGRAMMATA`. Le gare `RIFIUTATA` non sono visibili ai
clienti.

Vincoli:

- `CHECK (data_ora_fine > data_ora_inizio)`.
- `UNIQUE (occupazione_tracciato_id)`; più righe `NULL` sono ammesse durante
  l'attesa o dopo un rifiuto.
- `UNIQUE (chiave_prenotazione)`.
- Un `CHECK` richiede `occupazione_tracciato_id` valorizzato e
  `data_prossimo_tentativo` nullo per `PROGRAMMATA`; per `IN_ATTESA`
  l'occupazione deve essere nulla e il prossimo tentativo valorizzato; per
  `RIFIUTATA` occupazione e prossimo tentativo sono nulli.
- `motivo_rifiuto` è valorizzato soltanto per `RIFIUTATA`.
- Indice su `(data_ora_inizio)` per elencare le gare in ordine temporale.
- Indice su `(stato_pianificazione, data_prossimo_tentativo)` per recuperare
  i tentativi da ripetere.

### `iscrizione`

| Colonna | Tipo | Vincoli e significato |
| --- | --- | --- |
| `iscrizione_id` | `BIGINT UNSIGNED` | PK, generata dal servizio. |
| `gara_id` | `BIGINT UNSIGNED` | NOT NULL, FK verso `gara.gara_id`. |
| `utente_id` | `BIGINT UNSIGNED` | NOT NULL, identificativo opaco assegnato dallo User Service; nessuna FK tra database. |
| `stato` | `ENUM('CONFERMATA','ANNULLATA')` | NOT NULL. |
| `data_creazione` | `DATETIME(6)` | NOT NULL. |
| `data_modifica` | `DATETIME(6)` | NOT NULL. |

`UNIQUE (gara_id, utente_id)` garantisce al massimo una riga per cliente e
gara. Dopo un annullamento, una nuova iscrizione aggiorna la stessa riga a
`CONFERMATA`, se la gara non è iniziata e c'è disponibilità. L'indice
`(gara_id, stato)` supporta il conteggio dei posti occupati.

### `risultato`

| Colonna | Tipo | Vincoli e significato |
| --- | --- | --- |
| `risultato_id` | `BIGINT UNSIGNED` | PK, generata dal servizio. |
| `iscrizione_id` | `BIGINT UNSIGNED` | NOT NULL, FK univoca verso `iscrizione.iscrizione_id`. |
| `tempo_migliore_ms` | `INT UNSIGNED` | NOT NULL, maggiore di zero; miglior tempo in millisecondi. |
| `data_creazione` | `DATETIME(6)` | NOT NULL. |
| `data_modifica` | `DATETIME(6)` | NOT NULL; aggiornata quando il gestore corregge il tempo. |

Un risultato appartiene a una sola iscrizione confermata. La classifica è
calcolata ordinando `tempo_migliore_ms` in modo crescente; le posizioni a pari
merito sono determinate in lettura e non memorizzate. I nomi mostrati sono
richiesti allo User Service, senza includere email o altri dati riservati.
La correzione di un tempo aggiorna la riga esistente identificata da
`iscrizione_id`; `gara.data_pubblicazione_risultati` resta valorizzato,
quindi la classifica pubblicata mostra il tempo corretto senza creare un
secondo risultato.

## Relazioni

```mermaid
flowchart LR
    subgraph user_db
        U[utente]
    end
    subgraph booking_db
        T[tracciato] --> O[occupazione_tracciato]
        O --> S[sessione]
        S --> P[prenotazione]
    end
    subgraph race_db
        G[gara] --> I[iscrizione]
        I --> R[risultato]
    end
    P -. utente_id esterno .-> U
    I -. utente_id esterno .-> U
    G -. tracciato_id esterno .-> T
    G -. occupazione_tracciato_id esterno .-> O
```

Le linee continue rappresentano chiavi esterne nello stesso database; le
linee tratteggiate rappresentano riferimenti applicativi tra servizi, senza
chiavi esterne.

## Vincoli di dominio e concorrenza

### Capienza

- La capienza di una sessione o gara deve essere positiva e non superare la
  capienza massima del tracciato. Per le gare il Race Service chiede al
  Booking Service di verificare la capienza durante la riserva.
- Per prenotare, il Booking Service avvia una transazione e blocca la riga
  della sessione (`SELECT ... FOR UPDATE`), verifica il numero di righe
  `CONFERMATA` e inserisce o riattiva la prenotazione solo se resta un posto.
- Per iscrivere a una gara, il Race Service applica lo stesso schema
  bloccando la riga della gara.
- Le chiavi univoche su sessione/utente e gara/utente impediscono duplicati
  anche se arrivano richieste ripetute.

### Sovrapposizione degli utilizzi

MySQL non fornisce un vincolo di esclusione per intervalli temporali. Il
Booking Service serializza quindi le creazioni e modifiche delle occupazioni
bloccando la riga del tracciato nella stessa transazione, poi cerca
sovrapposizioni con la condizione
`esistente.data_ora_inizio < richiesta.data_ora_fine AND esistente.data_ora_fine > richiesta.data_ora_inizio`.
Se ne trova una, rifiuta l'operazione; altrimenti inserisce o aggiorna
l'occupazione. La regola copre sessione-sessione, gara-gara e sessione-gara.

### Disattivazione e integrità storica

Il tracciato non viene cancellato fisicamente. Per disattivarlo, il Booking
Service blocca la riga del tracciato, verifica che non esistano occupazioni
future e imposta `attivo = FALSE`. La creazione di nuove occupazioni richiede
`attivo = TRUE`. Sessioni, prenotazioni, gare e risultati passati restano
consultabili.

### Vincoli applicativi aggiuntivi

- Sessioni e gare devono iniziare nel futuro al momento della creazione.
- Una prenotazione o iscrizione può essere annullata solo prima dell'inizio
  dell'attività; gli aggiornamenti di stato sono idempotenti.
- I risultati possono essere inseriti soltanto dopo la fine della gara e per
  iscrizioni confermate. La pubblicazione richiede almeno un risultato valido
  e aggiorna `gara.data_pubblicazione_risultati`.
- La modifica della capienza massima di un tracciato non può renderla
  inferiore alla capienza richiesta dalle sessioni o gare future associate.


## API REST

### Convenzioni

- Gli endpoint pubblici hanno prefisso `/api/v1`; richieste e risposte usano
  JSON.
- I nomi dei campi JSON sono in `camelCase` e in italiano.
- Date e orari sono ISO 8601 in UTC, per esempio
  `2026-07-18T14:30:00Z`.
- Gli endpoint protetti ricevono una credenziale opaca nell'intestazione
  `Authorization: Bearer ...`; ogni servizio la fa verificare allo User
  Service. Il ruolo non viene mai accettato nei dati di registrazione.
- Le sessioni scadono dopo otto ore e possono essere revocate subito tramite
  logout.
- Ogni cliente può leggere o modificare soltanto le proprie prenotazioni e
  iscrizioni.
- I servizi chiamano gli endpoint `/api/v1/interno` con credenziali di
  servizio, non con quelle del browser.

### Autenticazione e tracciati

| Metodo e percorso | Permesso | Richiesta | Risposta e condizioni |
| --- | --- | --- | --- |
| `POST /api/v1/autenticazione/registrazione` | Visitatore | `nome`, `cognome`, `email`, `password` | `201 Created`; restituisce `utenteId`, nome, cognome, email e ruolo `CLIENTE`. Email già registrata: `409`. |
| `POST /api/v1/autenticazione/accesso` | Visitatore | `email`, `password` | `200 OK`; restituisce `utenteId`, `ruolo`, `credenzialeAccesso` opaca e `dataScadenza`. Credenziali errate: `401`. |
| `POST /api/v1/autenticazione/uscita` | Cliente o gestore autenticato | Credenziale nell'intestazione `Authorization` | `204 No Content`; revoca la sessione. Ripetere la richiesta è idempotente. |
| `GET /api/v1/tracciati` | Visitatore, cliente, gestore | Facoltativo: `includiDisattivi=true` (solo gestore) | `200 OK`; elenco con `tracciatoId`, nome, descrizione, lunghezza, capienza e stato. A visitatori e clienti sono mostrati solo tracciati attivi. |
| `GET /api/v1/tracciati/{tracciatoId}` | Visitatore, cliente, gestore | — | `200 OK`; dettaglio del tracciato. Ai visitatori e clienti non sono mostrati tracciati disattivati; risorsa assente o non visibile: `404`. |
| `POST /api/v1/tracciati` | Gestore | `nome`, `descrizione`, `lunghezzaM`, `capienzaMassima` | `201 Created`; restituisce il tracciato creato. Dati non validi: `400`. |
| `PATCH /api/v1/tracciati/{tracciatoId}` | Gestore | Uno o più campi modificabili: `nome`, `descrizione`, `lunghezzaM`, `capienzaMassima` | `200 OK`; restituisce il tracciato aggiornato. Capienza incompatibile con attività future: `409`. |
| `DELETE /api/v1/tracciati/{tracciatoId}` | Gestore | — | Disattivazione logica, senza cancellare lo storico; `204 No Content`. Sessioni o gare future: `409 TRACCIATO_CON_ATTIVITA_FUTURE`. |

### Sessioni e prenotazioni

| Metodo e percorso | Permesso | Richiesta | Risposta e condizioni |
| --- | --- | --- | --- |
| `POST /api/v1/sessioni` | Gestore | `tracciatoId`, `dataOraInizio`, `durataMinuti`, `capienza` | `201 Created`; restituisce sessione, intervallo e capienza. Tracciato inattivo, orario passato, capienza non valida o sovrapposizione: `409`. |
| `GET /api/v1/sessioni` | Cliente, gestore | Filtri facoltativi: `tracciatoId`, `da`, `a` | `200 OK`; sessioni future con tracciato, intervallo, capienza, posti occupati, posti disponibili e indicazione `prenotabile`. |
| `POST /api/v1/sessioni/{sessioneId}/prenotazioni` | Cliente autenticato | Nessun corpo | `201 Created` per una prenotazione nuova; `200 OK` se riattiva una riga annullata. Restituisce `prenotazioneId`, `sessioneId`, `stato`. Sessione piena, iniziata o non prenotabile, oppure prenotazione già attiva: `409`. |
| `GET /api/v1/prenotazioni/mie` | Cliente autenticato | Facoltativo: `stato` | `200 OK`; solo prenotazioni del cliente, incluse quelle annullate, con tracciato, data, orario e stato. |
| `DELETE /api/v1/prenotazioni/{prenotazioneId}` | Cliente proprietario | — | Annulla la prenotazione e libera un posto; `204 No Content`. Ripetere la cancellazione non libera altri posti. Prenotazione altrui o inesistente: `404`; sessione già iniziata: `409`. |
| `GET /api/v1/sessioni/{sessioneId}/prenotazioni` | Gestore | — | `200 OK`; elenco delle prenotazioni e relativi stati, posti occupati e posti disponibili. Sessione inesistente: `404`. |

### Gare, iscrizioni e risultati

| Metodo e percorso | Permesso | Richiesta | Risposta e condizioni |
| --- | --- | --- | --- |
| `POST /api/v1/gare` | Gestore | `nome`, `tracciatoId`, `dataOraInizio`, `durataMinuti`, `capienzaMassima` | `201 Created` se la gara è subito programmata; `202 Accepted` se resta `IN_ATTESA` per un problema temporaneo con Booking. Restituisce `garaId` e `statoPianificazione`. Vincoli di dominio non validi: `409`. |
| `GET /api/v1/gare` | Cliente, gestore | Filtri facoltativi: `da`, `a`, `tracciatoId` | `200 OK`; solo gare future `PROGRAMMATA`, con nome, tracciato, data, orario, capienza e posti disponibili. Nessuna gara corrispondente: lista vuota. |
| `GET /api/v1/gare/{garaId}` | Gestore | — | `200 OK`; dettaglio e `statoPianificazione`, inclusi gli stati tecnici `IN_ATTESA` e `RIFIUTATA`; per un rifiuto restituisce anche `motivoRifiuto`. Gara inesistente: `404`. |
| `POST /api/v1/gare/{garaId}/iscrizioni` | Cliente autenticato | Nessun corpo | `201 Created` per una nuova iscrizione; `200 OK` se riattiva una riga annullata. Restituisce `iscrizioneId`, `garaId`, `stato`. Gara non `PROGRAMMATA`, piena, iniziata, non prenotabile o iscrizione già attiva: `409`. |
| `GET /api/v1/iscrizioni/mie` | Cliente autenticato | Facoltativo: `stato` | `200 OK`; solo iscrizioni del cliente, incluse quelle annullate, con gara, tracciato, data, orario e stato. |
| `DELETE /api/v1/iscrizioni/{iscrizioneId}` | Cliente proprietario | — | Annulla l'iscrizione e libera un posto; `204 No Content`. Ripetere la cancellazione non libera altri posti. Iscrizione altrui o inesistente: `404`; gara già iniziata: `409`. |
| `GET /api/v1/gare/{garaId}/iscrizioni` | Gestore | — | `200 OK`; partecipanti confermati, numero di iscritti e posti disponibili aggiornati. Gara non programmata o inesistente: `404`. |
| `PUT /api/v1/gare/{garaId}/iscrizioni/{iscrizioneId}/risultato` | Gestore | `tempoMiglioreMs` (intero positivo) | `201 Created` se inserisce il primo risultato; `200 OK` se corregge quello esistente. Gara non terminata o iscrizione non confermata: `409`. |
| `PUT /api/v1/gare/{garaId}/risultati/pubblicazione` | Gestore | Nessun corpo | `200 OK`; restituisce `dataPubblicazione`. Gara non terminata o senza risultati validi: `409`. La ripetizione della pubblicazione è idempotente. |
| `GET /api/v1/gare/{garaId}/classifica` | Cliente, gestore | — | `200 OK`; classifica pubblicata con posizione, nome, cognome e tempo migliore. Risultati non pubblicati: `409 RISULTATI_NON_PUBBLICATI`. |
| `GET /api/v1/tracciati/{tracciatoId}/storico-tempi` | Cliente, gestore | Facoltativi: `da`, `a` | `200 OK`; storico dei soli risultati pubblicati per il tracciato, con nome, cognome e tempo migliore. Nessun risultato: lista vuota. |

La classifica ordina i tempi in millisecondi in ordine crescente; i pari merito
ricevono la stessa posizione. Gli endpoint di lettura non restituiscono email.
La correzione di un risultato già pubblicato aggiorna la stessa risorsa e il
nuovo tempo resta visibile senza una seconda pubblicazione.

### API interne tra microservizi

| Metodo e percorso | Permesso | Richiesta | Risposta e condizioni |
| --- | --- | --- | --- |
| `POST /api/v1/interno/autenticazione/verifica` | Booking o Race Service, con `X-Credenziale-Servizio` | `credenziale` opaca dell'utente | `200 OK`; restituisce `utenteId`, `ruolo` e `dataScadenza` se la sessione è valida. Credenziale tecnica assente o non valida: `401`; credenziale utente scaduta o revocata: `401`. |
| `GET /api/v1/interno/tracciati/{tracciatoId}` | Race Service, con `X-Credenziale-Servizio` | — | `200 OK`; restituisce nome, capienza e stato del tracciato, anche se disattivato per consultazioni storiche. |
| `POST /api/v1/interno/occupazioni-tracciato` | Race Service, con `X-Credenziale-Servizio` | `tracciatoId`, `dataOraInizio`, `dataOraFine`, `capienzaRichiesta`, `chiavePrenotazione` | `201 Created`; restituisce `occupazioneId`. Una chiave ripetuta restituisce l'occupazione esistente con `200 OK`. Tracciato inattivo, capienza non valida o sovrapposizione: `409`. |
| `PUT /api/v1/interno/occupazioni-tracciato/{chiavePrenotazione}` | Race Service, con `X-Credenziale-Servizio` | `tracciatoId`, `dataOraInizio`, `dataOraFine`, `capienzaRichiesta` | `200 OK`; aggiorna l'occupazione esistente se non crea sovrapposizioni e la capienza è valida. |
| `DELETE /api/v1/interno/occupazioni-tracciato/{chiavePrenotazione}` | Race Service, con `X-Credenziale-Servizio` | — | Libera l'occupazione della gara; `204 No Content`. Ripetere la richiesta è idempotente. |
| `POST /api/v1/interno/utenti/nomi-pubblici` | Race Service, con `X-Credenziale-Servizio` | `utentiId` | `200 OK`; restituisce per ciascun identificativo soltanto `utenteId`, `nome` e `cognome`, senza email o credenziali. |

Ogni chiamata alle API interne include `X-Credenziale-Servizio`, con una
credenziale distinta per il servizio chiamante. Le credenziali sono fornite
tramite configurazione d'ambiente, non salvate nel repository; le API interne
accettano soltanto i servizi autorizzati e non sono esposte ai client. HTTPS
protegge la comunicazione, mentre la credenziale identifica il servizio senza
richiedere mTLS o un sistema OAuth2.

Il Race Service salva prima la gara in stato `IN_ATTESA` con una
`chiavePrenotazione` stabile, poi chiede al Booking Service di creare
l'occupazione. Se la risposta è positiva, salva l'identificativo
dell'occupazione e passa a `PROGRAMMATA`. Un conflitto definitivo porta a
`RIFIUTATA` e la richiesta termina con `409`.

Se la chiamata va in timeout o il servizio non è raggiungibile, la gara resta
`IN_ATTESA`: il Race Service pianifica un nuovo tentativo con la stessa
chiave. In questo modo, se Booking aveva già creato l'occupazione ma la
risposta è andata persa, la richiesta ripetuta restituisce la stessa
occupazione invece di crearne un'altra. Il processo di recupero riprende le
gare in attesa anche dopo il riavvio del Race Service. La richiesta iniziale
restituisce `202 Accepted` finché la programmazione non è confermata.

Ogni microservizio verifica la credenziale con lo User Service prima di
eseguire una richiesta protetta e ricava da quella risposta utente e ruolo.
La credenziale non va registrata nei log. Se lo User Service non è
raggiungibile, la richiesta protetta fallisce con `503`; non viene autorizzata
in modo permissivo.

### Errori

Gli errori usano un oggetto JSON uniforme:

```json
{
  "codice": "POSTI_ESAURITI",
  "messaggio": "Non ci sono posti disponibili.",
  "dettagli": []
}
```

| HTTP | Codice tipico | Significato |
| --- | --- | --- |
| `400` | `RICHIESTA_NON_VALIDA` | Campo mancante, formato errato o valore fuori dai limiti. |
| `401` | `NON_AUTENTICATO`, `SERVIZIO_NON_AUTENTICATO` | Credenziale utente o credenziale tecnica assente, non valida o scaduta. |
| `403` | `NON_AUTORIZZATO`, `SERVIZIO_NON_AUTORIZZATO` | Utente senza il ruolo richiesto o servizio autenticato senza permesso per l'endpoint. |
| `404` | `RISORSA_NON_TROVATA` | Risorsa inesistente o non appartenente al cliente autenticato. |
| `409` | `EMAIL_GIA_REGISTRATA`, `POSTI_ESAURITI`, `SOVRAPPOSIZIONE`, `PRENOTAZIONE_ATTIVA_ESISTENTE`, `ISCRIZIONE_ATTIVA_ESISTENTE`, `TRACCIATO_NON_ATTIVO`, `TRACCIATO_CON_ATTIVITA_FUTURE`, `ATTIVITA_GIA_INIZIATA`, `GARA_NON_PROGRAMMATA`, `GARA_NON_TERMINATA`, `NESSUN_RISULTATO_DA_PUBBLICARE`, `RISULTATI_NON_PUBBLICATI` | Conflitto con lo stato o con una regola di dominio. |
| `503` | `SERVIZIO_DIPENDENTE_NON_DISPONIBILE` | Un microservizio necessario non è raggiungibile; l'operazione non è confermata. |
| `500` | `ERRORE_INTERNO` | Errore inatteso; la risposta non espone stack trace o dati sensibili. |
