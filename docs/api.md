# Dati e contratti REST

## Stato del documento

Questa sezione definisce il modello dati proposto per Kart Play.

Scelte concordate finora:

- Una sola istanza MySQL ospita tre database distinti: `user_db`,
  `booking_db` e `race_db`.
- Ogni microservizio accede in lettura e scrittura soltanto al proprio
  database. I riferimenti tra servizi sono identificativi opachi, senza
  chiavi esterne tra database.
- Il Booking Service possiede la programmazione delle gare insieme
  all'agenda dei tracciati; il Race Service conserva i riferimenti alle gare,
  le iscrizioni e i risultati.
- Gli annullamenti aggiornano lo stato della prenotazione o iscrizione
  esistente. Una nuova conferma riattiva la stessa riga; non è richiesto
  conservare lo storico dei tentativi di annullamento.
- Le credenziali di accesso sono opache, scadono dopo otto ore e vengono
  revocate al logout. Per semplicità è attiva una sola sessione per account;
  un token generato con `SecureRandom` è memorizzato soltanto come hash
  SHA-256 e la sua scadenza è conservata nella riga `utente`.
- Spring Security gestisce l'autenticazione e l'autorizzazione; le password
  sono memorizzate con BCrypt. Le chiamate interne usano credenziali
  distinte per servizio configurate tramite variabili d'ambiente.
- Il frontend locale, raggiungibile da `http://localhost:8080`, chiama
  direttamente User Service su `http://localhost:8081`, Booking Service su
  `http://localhost:8082` e Race Service su `http://localhost:8083`, senza
  API Gateway. Le tre API consentono CORS soltanto dall'origine esatta
  `http://localhost:8080`. In locale i servizi comunicano tra loro su HTTP
  nella rete Docker; HTTPS è previsto per un eventuale ambiente distribuito
  reale.
- Ogni servizio usa credenziali MySQL con accesso limitato al proprio
  database, anche se i tre database risiedono sulla stessa istanza.

## Convenzioni comuni

- Le chiavi primarie generate dal servizio sono
  `BIGINT UNSIGNED AUTO_INCREMENT`; una tabella di riferimento locale può
  usare come chiave primaria l'identificativo assegnato da un altro servizio.
- Un identificativo appartenente a un altro servizio viene memorizzato come
  `BIGINT UNSIGNED`, ma non come chiave esterna.
- Date e orari sono memorizzati in UTC con `DATETIME(6)`.
- Gli intervalli sono rappresentati da `data_ora_inizio` e `data_ora_fine`;
  la durata si ricava dalla loro differenza.
- I nomi delle tabelle e delle colonne sono in italiano e `snake_case`.
- I tracciati non vengono eliminati fisicamente: il flag `attivo` permette di
  preservare i riferimenti e lo storico.

L'ambiente comune usa MySQL 8.4.13 LTS; questa versione applica i vincoli
`CHECK`. I servizi devono comunque validare i dati in ingresso e verificare
i vincoli che coinvolgono più righe o database.

## Database `user_db` — User Service

### `utente`

| Colonna | Tipo | Vincoli e significato |
| --- | --- | --- |
| `utente_id` | `BIGINT UNSIGNED` | PK, generata dal servizio. |
| `nome` | `VARCHAR(100)` | NOT NULL. |
| `cognome` | `VARCHAR(100)` | NOT NULL. |
| `email` | `VARCHAR(254)` | NOT NULL, univoca dopo normalizzazione in minuscolo. |
| `hash_password` | `VARCHAR(255)` | NOT NULL; contiene esclusivamente l'hash BCrypt della password. |
| `ruolo` | `ENUM('CLIENTE','GESTORE')` | NOT NULL; la registrazione pubblica assegna `CLIENTE`. |
| `data_creazione` | `DATETIME(6)` | NOT NULL. |
| `hash_credenziale` | `BINARY(32)` | NULL se non esiste una sessione attiva; altrimenti hash SHA-256 del token opaco generato con `SecureRandom`. |
| `data_scadenza_sessione` | `DATETIME(6)` | NULL senza sessione attiva; altrimenti otto ore dopo l'accesso. |

Il ruolo è un valore singolo perché il dominio prevede soltanto cliente e
gestore e non richiede ruoli multipli. L'account `GESTORE` viene predisposto
dal sistema, non scelto dall'utente in fase di registrazione.

Vincoli e indici aggiuntivi:

- `UNIQUE (hash_credenziale)`; i valori `NULL` sono ammessi per gli account
  senza sessione attiva.
- Un `CHECK` richiede che `hash_credenziale` e `data_scadenza_sessione` siano
  entrambi `NULL` oppure entrambi valorizzati.

Ogni account può avere una sola sessione attiva. Lo User Service genera il
token con `SecureRandom`, lo restituisce al client e conserva soltanto il suo
hash SHA-256 e la scadenza di otto ore. Un nuovo accesso sostituisce hash e
scadenza precedenti. Il logout calcola l'hash del token presentato ed esegue
un singolo aggiornamento atomico che imposta entrambi i campi a `NULL` solo
se `hash_credenziale = :hashRicevuto`. Se un nuovo accesso ha già sostituito
il token, l'aggiornamento non modifica la riga e non revoca la sessione nuova.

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
| `capienza_richiesta` | `INT UNSIGNED` | NOT NULL, maggiore di zero; il limite del tracciato viene verificato nella transazione di programmazione. |

Vincoli:

- `CHECK (data_ora_fine > data_ora_inizio)`.
- `CHECK (capienza_richiesta > 0)`.
- FK `tracciato_id` verso `tracciato.tracciato_id`; la cancellazione del
  tracciato è rifiutata se esistono occupazioni associate.
- Indice su `(tracciato_id, data_ora_inizio, data_ora_fine)` per verificare la
  disponibilità e trovare gli utilizzi futuri.

La sessione o la gara collega la propria riga di occupazione tramite una
chiave esterna univoca. `capienza_richiesta` è verificata dal Booking Service
rispetto alla capienza del tracciato e permette di rifiutare riduzioni che
renderebbero non valida un'attività futura. L'occupazione e la relativa
sessione o gara vengono create nella stessa transazione.

### `sessione`

| Colonna | Tipo | Vincoli e significato |
| --- | --- | --- |
| `sessione_id` | `BIGINT UNSIGNED` | PK, generata dal servizio. |
| `occupazione_id` | `BIGINT UNSIGNED` | NOT NULL, FK univoca verso `occupazione_tracciato.occupazione_id`. |
| `data_creazione` | `DATETIME(6)` | NOT NULL. |

Il servizio garantisce che l'occupazione collegata abbia
`occupazione_tracciato.tipo_occupazione = 'SESSIONE'`. Orario, tracciato e
capienza si leggono da `occupazione_tracciato`.

### `gara`

Il Booking Service è proprietario della programmazione delle gare, quindi
questa tabella risiede in `booking_db`.

| Colonna | Tipo | Vincoli e significato |
| --- | --- | --- |
| `gara_id` | `BIGINT UNSIGNED` | PK, generata dal servizio. |
| `nome` | `VARCHAR(150)` | NOT NULL. |
| `occupazione_id` | `BIGINT UNSIGNED` | NOT NULL, FK univoca verso `occupazione_tracciato.occupazione_id`. |
| `data_creazione` | `DATETIME(6)` | NOT NULL. |
| `data_modifica` | `DATETIME(6)` | NOT NULL. |

Il servizio garantisce che l'occupazione collegata abbia
`tipo_occupazione = 'GARA'`. Tracciato, intervallo e capienza sono letti
dall'occupazione; ogni gara e la sua occupazione vengono salvate insieme
nella stessa transazione.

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

### `gara_riferimento`

Il Race Service non duplica i dati di programmazione: conserva soltanto
l'identificativo assegnato dal Booking Service e la data di pubblicazione dei
risultati. La riga funge anche da lock locale per serializzare le iscrizioni
concorrenti.

| Colonna | Tipo | Vincoli e significato |
| --- | --- | --- |
| `gara_id` | `BIGINT UNSIGNED` | PK, identificativo assegnato dal Booking Service; non è una chiave esterna tra database. |
| `data_pubblicazione_risultati` | `DATETIME(6)` | NULL finché i risultati non sono pubblicati. |

Il riferimento viene creato alla prima iscrizione e riutilizzato per le
operazioni successive. La chiave primaria garantisce una sola riga per gara;
le iscrizioni hanno una FK locale verso questa riga. All'inizio della
transazione che registra o riattiva un'iscrizione, Race esegue un upsert sulla
chiave primaria `gara_id` e poi legge la riga con `SELECT ... FOR UPDATE`,
nella stessa transazione. Se due prime iscrizioni arrivano insieme, il vincolo
univoco dell'upsert serializza la creazione: una sola riga viene inserita e
entrambe le richieste bloccano poi la stessa riga. L'upsert non modifica
`data_pubblicazione_risultati`.

### `iscrizione`

| Colonna | Tipo | Vincoli e significato |
| --- | --- | --- |
| `iscrizione_id` | `BIGINT UNSIGNED` | PK, generata dal servizio. |
| `gara_id` | `BIGINT UNSIGNED` | NOT NULL, FK verso `gara_riferimento.gara_id`; l'identificativo è stato assegnato dal Booking Service. |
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
Prima della pubblicazione il gestore può correggere il tempo aggiornando la
riga esistente identificata da `iscrizione_id`. Dopo la pubblicazione i
risultati sono immutabili.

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
        O --> G[gara]
    end
    subgraph race_db
        GR[gara_riferimento] --> I[iscrizione]
        I --> R[risultato]
    end
    P -. utente_id esterno .-> U
    I -. utente_id esterno .-> U
    GR -. gara_id assegnato da Booking .-> G
```

Le linee continue rappresentano chiavi esterne nello stesso database; le
linee tratteggiate rappresentano riferimenti applicativi tra servizi, senza
chiavi esterne.

## Vincoli di dominio e concorrenza

### Capienza

- La capienza di una sessione o gara deve essere positiva e non superare la
  capienza massima del tracciato. Booking verifica la regola nella stessa
  transazione che crea l'occupazione.
- Per una nuova prenotazione o la riattivazione di una riga annullata, Booking
  avvia una transazione, blocca la riga della sessione con `SELECT ... FOR UPDATE`,
  verifica i posti confermati e aggiorna la prenotazione solo se resta
  capienza. L'annullamento blocca la stessa riga ma non controlla la
  disponibilità: cambia soltanto lo stato e libera il posto.
- Un cliente non può avere due prenotazioni confermate in orari sovrapposti,
  anche su tracciati diversi; due sessioni consecutive sono ammesse. Per questo
  la prenotazione blocca, in ordine di `sessione_id`, anche le altre sessioni che
  si svolgono nello stesso intervallo. La transazione usa `READ COMMITTED`, così
  i controlli dopo il blocco vedono le prenotazioni appena confermate.
- Per una nuova iscrizione o la riattivazione di una riga annullata, Race
  recupera prima i dati aggiornati della gara da Booking; nella stessa
  transazione esegue l'upsert di `gara_riferimento`, la legge con
  `SELECT ... FOR UPDATE`, conta le iscrizioni confermate e scrive solo se
  resta capienza. L'annullamento blocca la riga locale ma non controlla la
  disponibilità: cambia soltanto lo stato e libera il posto.
- Le chiavi univoche su sessione/utente e gara/utente impediscono duplicati
  anche se arrivano richieste ripetute.
- La verifica della disponibilità dei posti si applica soltanto a nuove
  prenotazioni o iscrizioni e alle riattivazioni, mai agli annullamenti.

### Sovrapposizione degli utilizzi

MySQL non fornisce un vincolo di esclusione per intervalli temporali. Il
Booking Service serializza quindi creazioni e modifiche di sessioni e gare
bloccando prima la riga del tracciato nella stessa transazione, poi cerca
sovrapposizioni con la condizione
`esistente.data_ora_inizio < richiesta.data_ora_fine AND esistente.data_ora_fine > richiesta.data_ora_inizio`.
Se ne trova una, rifiuta l'operazione; altrimenti inserisce insieme
l'occupazione e la sessione o gara. La regola copre sessione-sessione,
gara-gara e sessione-gara.

### Disattivazione e integrità storica

Il tracciato non viene cancellato fisicamente. Per disattivarlo o modificarne
la capienza, il Booking Service blocca prima la riga del tracciato, verifica
le occupazioni future e poi aggiorna i dati. La creazione di nuove
occupazioni usa lo stesso ordine di lock e richiede `attivo = TRUE`.
Sessioni, prenotazioni, gare e risultati passati restano consultabili.

### Vincoli applicativi aggiuntivi

- Sessioni e gare devono iniziare nel futuro al momento della creazione.
- Una prenotazione o iscrizione può essere annullata solo prima dell'inizio
  dell'attività; gli aggiornamenti di stato sono idempotenti.
- I risultati possono essere inseriti o corretti soltanto prima della
  pubblicazione, dopo la fine della gara e per un'iscrizione confermata che
  appartiene alla gara indicata. La pubblicazione richiede almeno un risultato
  valido e aggiorna `gara_riferimento.data_pubblicazione_risultati`.
- Inserimento o correzione dei risultati e pubblicazione bloccano la stessa
  riga `gara_riferimento`, così una modifica concorrente non può essere
  confermata dopo la pubblicazione.
- La modifica della capienza massima di un tracciato non può renderla
  inferiore alla capienza richiesta dalle sessioni o gare future associate.


## API REST

### Convenzioni

- Gli endpoint pubblici hanno prefisso `/api/v1`; richieste e risposte usano
  JSON.
- Ogni richiesta è inviata alla base URL del servizio indicato nella relativa
  sezione; lo stesso percorso può quindi essere esposto da servizi diversi.
- I nomi dei campi JSON sono in `camelCase` e in italiano.
- Date e orari sono ISO 8601 in UTC, per esempio
  `2026-07-18T14:30:00Z`.
- Spring Security protegge gli endpoint e applica i permessi associati al
  ruolo. Gli endpoint protetti ricevono una credenziale opaca nell'intestazione
  `Authorization: Bearer ...`; Booking e Race la fanno verificare allo User
  Service. Il ruolo non viene mai accettato nei dati di registrazione.
- Le sessioni scadono dopo otto ore e possono essere revocate subito tramite
  logout. User Service genera i token con `SecureRandom` e ne conserva
  l'hash SHA-256; le password sono protette con BCrypt.
- Ogni cliente può leggere o modificare soltanto le proprie prenotazioni e
  iscrizioni.
- I servizi chiamano gli endpoint `/api/v1/interno` con credenziali di
  servizio distinte, configurate tramite variabili d'ambiente, non con quelle
  del browser. In locale le chiamate usano HTTP nella rete Docker; HTTPS è
  previsto per un eventuale ambiente distribuito reale.

### Autenticazione (User Service)

| Metodo e percorso | Permesso | Richiesta | Risposta e condizioni |
| --- | --- | --- | --- |
| `POST /api/v1/autenticazione/registrazione` | Visitatore | `nome`, `cognome`, `email`, `password` | `201 Created`; restituisce `utenteId`, nome, cognome, email e ruolo `CLIENTE`. Email già registrata: `409`. |
| `POST /api/v1/autenticazione/accesso` | Visitatore | `email`, `password` | `200 OK`; restituisce `utenteId`, `ruolo`, `credenzialeAccesso` opaca e `dataScadenza`. Credenziali errate: `401`. |
| `POST /api/v1/autenticazione/uscita` | Cliente o gestore autenticato | Credenziale nell'intestazione `Authorization` | `204 No Content`; invalida la sessione con un aggiornamento atomico condizionato all'hash del token presentato. Se il token è già stato sostituito, non revoca la sessione nuova; nessuna riga corrispondente è un esito idempotente. |

### Tracciati (Booking Service)

| Metodo e percorso | Permesso | Richiesta | Risposta e condizioni |
| --- | --- | --- | --- |
| `GET /api/v1/tracciati` | Visitatore, cliente, gestore | — | `200 OK`; elenco ordinato per nome con `tracciatoId`, nome, descrizione, `lunghezzaM`, `capienzaMassima` e `attivo`. Sono restituiti soltanto tracciati attivi; se non ce ne sono, restituisce `[]`. |
| `GET /api/v1/tracciati/{tracciatoId}` | Visitatore, cliente, gestore | — | `200 OK`; dettaglio del tracciato. Ai visitatori e clienti non sono mostrati tracciati disattivati; risorsa assente o non visibile: `404`. |
| `POST /api/v1/tracciati` | Gestore | `nome`, `descrizione`, `lunghezzaM`, `capienzaMassima` | `201 Created`; restituisce il tracciato creato. Tutti i campi sono obbligatori: nome fino a 150 caratteri, descrizione fino a 1000, lunghezza e capienza intere e maggiori di zero. Dati non validi: `400`. |
| `PATCH /api/v1/tracciati/{tracciatoId}` | Gestore | Uno o più campi modificabili: `nome`, `descrizione`, `lunghezzaM`, `capienzaMassima` | `200 OK`; restituisce il tracciato aggiornato. Valgono gli stessi limiti della creazione. Capienza incompatibile con attività future: `409 TRACCIATO_CON_ATTIVITA_FUTURE`; tracciato disattivato: `409 TRACCIATO_NON_ATTIVO`. |
| `DELETE /api/v1/tracciati/{tracciatoId}` | Gestore | — | Disattivazione logica, senza cancellare lo storico; `204 No Content`. Sessioni o gare future: `409 TRACCIATO_CON_ATTIVITA_FUTURE`. Ripetere la richiesta restituisce ancora `204`. |

Per modifica e disattivazione un'attività in corso conta come futura finché non
è terminata. La riattivazione di un tracciato non è prevista. Le letture
pubbliche non richiedono una credenziale, ma se ne ricevono una scaduta o non
valida rispondono `401`.

### Sessioni e prenotazioni (Booking Service)

| Metodo e percorso | Permesso | Richiesta | Risposta e condizioni |
| --- | --- | --- | --- |
| `POST /api/v1/sessioni` | Gestore | `tracciatoId`, `dataOraInizio`, `durataMinuti`, `capienza` | `201 Created`; restituisce sessione, intervallo e capienza. Tracciato inattivo, orario passato, capienza non valida o sovrapposizione: `409`. |
| `GET /api/v1/sessioni` | Cliente, gestore | Filtri facoltativi: `tracciatoId`, `da`, `a` | `200 OK`; sessioni future con tracciato, intervallo, capienza, posti occupati, posti disponibili e indicazione `prenotabile`. |
| `POST /api/v1/sessioni/{sessioneId}/prenotazioni` | Cliente autenticato | Nessun corpo | `201 Created` per una prenotazione nuova; `200 OK` se riattiva una riga annullata. Restituisce `prenotazioneId`, `sessioneId`, `stato`. Sessione inesistente: `404`. Negli altri casi `409`, controllati in quest'ordine: sessione iniziata (`ATTIVITA_GIA_INIZIATA`), tracciato disattivato (`TRACCIATO_NON_ATTIVO`), già prenotata (`PRENOTAZIONE_ATTIVA_ESISTENTE`), sovrapposta a un'altra prenotazione del cliente (`SOVRAPPOSIZIONE`), piena (`POSTI_ESAURITI`). |
| `GET /api/v1/prenotazioni/mie` | Cliente autenticato | Facoltativo: `stato` | `200 OK`; solo prenotazioni del cliente, incluse quelle annullate, ordinate per `dataOraInizio` decrescente, con `prenotazioneId`, `sessioneId`, `tracciatoId`, `nomeTracciato`, `dataOraInizio`, `dataOraFine` e `stato`. Se non ce ne sono, restituisce `[]`. |
| `DELETE /api/v1/prenotazioni/{prenotazioneId}` | Cliente proprietario | — | Annulla la prenotazione e libera un posto; `204 No Content`. Ripetere la cancellazione non libera altri posti. Prenotazione altrui o inesistente: `404`; sessione già iniziata: `409`. |
| `GET /api/v1/sessioni/{sessioneId}/prenotazioni` | Gestore | — | `200 OK`; elenco delle prenotazioni con `utenteId`, nome, cognome e stato, posti occupati e posti disponibili. Sessione inesistente: `404`; User Service non disponibile per i nomi: `503`. |

### Programmazione gare (Booking Service)

| Metodo e percorso | Permesso | Richiesta | Risposta e condizioni |
| --- | --- | --- | --- |
| `POST /api/v1/gare` | Gestore | `nome`, `tracciatoId`, `dataOraInizio`, `durataMinuti`, `capienza` | `201 Created`; restituisce `garaId`, nome, tracciato, intervallo e capienza. Gara e occupazione sono create nella stessa transazione. Tracciato inattivo, orario passato, capienza non valida o sovrapposizione: `409`. |
| `GET /api/v1/gare` | Gestore | — | `200 OK`; elenco di tutte le gare programmate e passate con nome, tracciato, data e ora di inizio, data e ora di fine e capienza. |
| `GET /api/v1/gare/{garaId}` | Gestore | — | `200 OK`; restituisce `garaId`, nome, tracciato, intervallo e capienza. Gara inesistente: `404`. |

### Iscrizioni, risultati e classifiche (Race Service)

| Metodo e percorso | Permesso | Richiesta | Risposta e condizioni |
| --- | --- | --- | --- |
| `GET /api/v1/gare` | Cliente, gestore | Filtri facoltativi: `periodo` (`FUTURA` predefinito o `CONCLUSA`), `da`, `a`, `tracciatoId` | `200 OK`; gare corrispondenti con nome, tracciato, data, orario, capienza, posti disponibili e `risultatiPubblicati`. `FUTURA` seleziona gare non ancora iniziate; `CONCLUSA` quelle terminate, incluse le gare con risultati non pubblicati. Race compone i dati di Booking con le iscrizioni locali. Se Booking non è disponibile: `503`. |
| `POST /api/v1/gare/{garaId}/iscrizioni` | Cliente autenticato | Nessun corpo | `201 Created` per una nuova iscrizione; `200 OK` se riattiva una riga annullata. Restituisce `iscrizioneId`, `garaId`, `stato`. Gara inesistente: `404`; gara piena, iniziata, tracciato inattivo o iscrizione già attiva: `409`. La disponibilità viene verificata con i dati aggiornati del Booking Service; se Booking non è raggiungibile: `503`. |
| `GET /api/v1/iscrizioni/mie` | Cliente autenticato | Facoltativo: `stato` | `200 OK`; solo iscrizioni del cliente, incluse quelle annullate, con `iscrizioneId`, `garaId`, `nomeGara`, `tracciatoId`, `nomeTracciato`, `dataOraInizio`, `dataOraFine` e `stato`. Prima le gare future, dalla più vicina, poi quelle già iniziate o concluse, dalla più recente. Se non ce ne sono, restituisce `[]`. Se Booking non è disponibile o non fornisce i dati di una gara: `503`, senza elenco parziale. |
| `DELETE /api/v1/iscrizioni/{iscrizioneId}` | Cliente proprietario | — | Annulla l'iscrizione e libera un posto; `204 No Content`. Ripetere la cancellazione non libera altri posti. Iscrizione altrui o inesistente: `404`; gara già iniziata: `409`. Se Booking non è raggiungibile per verificare l'orario: `503`. |
| `GET /api/v1/gare/{garaId}/iscrizioni` | Gestore | — | `200 OK`; partecipanti confermati, numero di iscritti e posti disponibili aggiornati. Per ogni partecipante include `tempoMiglioreMs` se già registrato, anche prima della pubblicazione. Gara inesistente: `404`. |
| `PUT /api/v1/gare/{garaId}/iscrizioni/{iscrizioneId}/risultato` | Gestore | `tempoMiglioreMs` (intero positivo) | `201 Created` se inserisce il primo risultato; `200 OK` se corregge quello esistente prima della pubblicazione. Gara non terminata o iscrizione non confermata: `409`; iscrizione non appartenente alla gara: `404`. Risultati già pubblicati: `409 RISULTATI_GIA_PUBBLICATI`. |
| `PUT /api/v1/gare/{garaId}/risultati/pubblicazione` | Gestore | Nessun corpo | `200 OK`; restituisce `dataPubblicazione`. Gara non terminata o senza risultati validi: `409`. La ripetizione della pubblicazione è idempotente. |
| `GET /api/v1/gare/{garaId}/classifica` | Cliente, gestore | — | `200 OK`; classifica di una gara conclusa con risultati pubblicati, con posizione, nome, cognome e tempo migliore. Gara non terminata: `409 GARA_NON_TERMINATA`; risultati non pubblicati: `409 RISULTATI_NON_PUBBLICATI`. |
| `GET /api/v1/storico/tracciati` | Cliente, gestore | — | `200 OK`; elenco dei tracciati con almeno un risultato pubblicato, inclusi quelli disattivati, con `tracciatoId`, nome, `tracciatoAttivo` e `numeroGareConRisultatiPubblicati`. Permette di raggiungere lo storico senza passare dal catalogo prenotabile. |
| `GET /api/v1/tracciati/{tracciatoId}/storico-tempi` | Cliente, gestore | Facoltativi: `da`, `a` | `200 OK`; risultati pubblicati delle gare associate al tracciato, anche se disattivato, con nome, cognome, `dataOraGara` e tempo migliore. Nessun risultato: lista vuota. |

La classifica ordina i tempi in millisecondi in ordine crescente; i pari merito
ricevono la stessa posizione. Gli endpoint di lettura non restituiscono email.
La cronologia del tracciato è filtrata sui risultati pubblicati e non esclude
le gare passate di un tracciato disattivato.

#### Partecipanti alla gara (UE-15)

Per una gara esistente, anche senza iscritti, il gestore riceve un oggetto
con `garaId`, `capienza`, `numeroIscritti`, `postiDisponibili` e `partecipanti`.
La lista contiene solo le iscrizioni confermate, ordinate per `iscrizioneId`.
Ogni voce riporta `iscrizioneId`, `nome`, `cognome` e `tempoMiglioreMs` (nullo
se il tempo non è stato registrato). I conteggi derivano dalla stessa lista.
Se mancano i dati dei piloti, il servizio risponde con `503` per evitare
di mostrare un elenco parziale. Un cliente riceve `403`, un visitatore `401`.

### API interne tra microservizi

| Metodo e percorso | Permesso | Richiesta | Risposta e condizioni |
| --- | --- | --- | --- |
| `POST /api/v1/interno/autenticazione/verifica` | Booking o Race Service, con `X-Credenziale-Servizio` | `credenziale` opaca dell'utente | `200 OK`; restituisce `utenteId`, `ruolo` e `dataScadenza` se la sessione è valida. Credenziale tecnica assente o non valida: `401`; credenziale utente scaduta o revocata: `401`. |
| `GET /api/v1/interno/gare` | Race Service, con `X-Credenziale-Servizio` | Filtri facoltativi: `tracciatoId`, `da`, `a` | `200 OK`; elenco con `garaId`, `nome`, `tracciatoId`, `nomeTracciato`, `tracciatoAttivo`, `dataOraInizio`, `dataOraFine` e `capienzaMassima`. Include anche gare passate per comporre lo storico. |
| `GET /api/v1/interno/gare/{garaId}` | Race Service, con `X-Credenziale-Servizio` | — | `200 OK`; restituisce gli stessi dati per una gara. È consultabile anche se passata o associata a un tracciato disattivato; gara inesistente: `404`. |
| `POST /api/v1/interno/utenti/nomi-pubblici` | Booking o Race Service, con `X-Credenziale-Servizio` | `utentiId` | `200 OK`; restituisce per ciascun identificativo soltanto `utenteId`, `nome` e `cognome`, senza email o credenziali. |

Ogni chiamata alle API interne include `X-Credenziale-Servizio`, con una
credenziale distinta per il servizio chiamante, configurata tramite
variabili d'ambiente e mai salvata nel repository. In locale le chiamate
interne transitano sulla rete Docker privata e le API richiedono comunque la
credenziale del servizio; HTTPS sarà configurato per un eventuale ambiente
distribuito reale.

Race recupera i dati di programmazione tramite `GET /interno/gare/{garaId}`.
Se Booking non è disponibile, l'operazione dipendente da quei dati restituisce
`503` e non viene confermata.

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
| `404` | `RISORSA_NON_TROVATA`, `GARA_NON_TROVATA` | Risorsa inesistente, gara non trovata o risorsa non appartenente al cliente autenticato. |
| `409` | `CONFLITTO`, `EMAIL_GIA_REGISTRATA`, `POSTI_ESAURITI`, `SOVRAPPOSIZIONE`, `PRENOTAZIONE_ATTIVA_ESISTENTE`, `ISCRIZIONE_ATTIVA_ESISTENTE`, `ISCRIZIONE_NON_CONFERMATA`, `TRACCIATO_NON_ATTIVO`, `TRACCIATO_CON_ATTIVITA_FUTURE`, `ATTIVITA_GIA_INIZIATA`, `GARA_NON_TERMINATA`, `NESSUN_RISULTATO_DA_PUBBLICARE`, `RISULTATI_NON_PUBBLICATI`, `RISULTATI_GIA_PUBBLICATI` | Conflitto con lo stato o con una regola di dominio. |
| `503` | `SERVIZIO_DIPENDENTE_NON_DISPONIBILE` | Un microservizio necessario non è raggiungibile; la richiesta fallisce senza autorizzare o confermare un'operazione. |
| `500` | `ERRORE_INTERNO` | Errore inatteso; la risposta non espone stack trace o dati sensibili. |
