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

Il ruolo è un valore singolo perché il dominio prevede soltanto cliente e
gestore e non richiede ruoli multipli. L'account `GESTORE` viene predisposto
dal sistema, non scelto dall'utente in fase di registrazione.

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
| `occupazione_tracciato_id` | `BIGINT UNSIGNED` | NOT NULL, identificativo opaco dell'occupazione nel Booking Service; univoco. |
| `chiave_prenotazione` | `CHAR(36)` | NOT NULL, UUID stabile usato per creare o aggiornare la riserva nel Booking Service. |
| `data_ora_inizio` | `DATETIME(6)` | NOT NULL, in UTC. |
| `data_ora_fine` | `DATETIME(6)` | NOT NULL, successiva a `data_ora_inizio`. |
| `capienza_massima` | `INT UNSIGNED` | NOT NULL, maggiore di zero e non superiore alla capienza del tracciato. |
| `data_pubblicazione_risultati` | `DATETIME(6)` | NULL finché i risultati non sono pubblicati. |
| `data_creazione` | `DATETIME(6)` | NOT NULL. |

Il Race Service è proprietario dei dati della gara. Tracciato e occupazione
sono riferimenti a dati del Booking Service, non chiavi esterne. L'intervallo
è memorizzato anche nel Race Service per consultare le gare senza query
dirette al database Booking; le due copie devono essere aggiornate insieme
tramite il flusso REST concordato.

Vincoli:

- `CHECK (data_ora_fine > data_ora_inizio)`.
- `UNIQUE (occupazione_tracciato_id)`.
- `UNIQUE (chiave_prenotazione)`.
- Indice su `(data_ora_inizio)` per elencare le gare in ordine temporale.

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

Da definire nel prossimo passaggio della Issue #8.
