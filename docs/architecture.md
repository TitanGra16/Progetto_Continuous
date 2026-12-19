# Architettura

## Obiettivo e stato delle decisioni

Kart Play è progettato come applicazione web suddivisa in tre microservizi,
coerenti con le aree funzionali del progetto e proporzionati agli obiettivi
del corso. La suddivisione descritta è la base concordata per la Issue #8.

## Componenti e responsabilità

| Componente | Responsabilità | Dati di cui è proprietario |
| --- | --- | --- |
| Frontend web | Interfaccia per visitatori, clienti e gestore; mostra le funzionalità consentite e invia richieste ai servizi. | Nessun dato di dominio persistente. |
| User Service | Registrazione, autenticazione, profili e assegnazione/gestione dei ruoli. La registrazione pubblica assegna il ruolo cliente; l'account gestore è predisposto. | Utenti, credenziali protette, sessioni autenticate e ruoli. |
| Booking Service | Gestione dei tracciati, sessioni, prenotazioni e programmazione delle gare. È l'autorità sull'intera agenda e sulla capienza degli utilizzi. | Tracciati, sessioni, prenotazioni, gare e calendario degli utilizzi. |
| Race Service | Gestione delle iscrizioni alle gare, partecipanti, risultati, classifiche e storico. Recupera da Booking i dati di programmazione e li combina con le iscrizioni per mostrare i posti disponibili. | Riferimenti locali alle gare, iscrizioni e risultati. |

Ogni servizio è responsabile delle regole di dominio e delle scritture sui
propri dati. Gli altri componenti accedono a tali dati tramite le API del
servizio proprietario, non tramite query dirette sul suo database.

## Diagramma

```mermaid
flowchart LR
    Browser[Frontend web]
    User[User Service]
    Booking[Booking Service]
    Race[Race Service]
    UserDB[(Dati utenti)]
    BookingDB[(Dati tracciati, sessioni e gare)]
    RaceDB[(Riferimenti gare, iscrizioni e risultati)]

    Browser -->|REST/JSON| User
    Browser -->|REST/JSON| Booking
    Browser -->|REST/JSON| Race
    Race -->|REST: dati di programmazione| Booking
    Race -->|REST: nomi pubblici| User
    Booking -->|REST: nomi pubblici| User
    Booking -->|REST: verifica sessione| User
    Race -->|REST: verifica sessione| User
    User --> UserDB
    Booking --> BookingDB
    Race --> RaceDB
```

Il frontend locale è raggiungibile da `http://localhost:8080` e chiama
direttamente le API REST di User, Booking e Race, rispettivamente su
`http://localhost:8081`, `http://localhost:8082` e `http://localhost:8083`,
con payload JSON e senza API Gateway. I servizi comunicano tra loro su HTTP
nella rete Docker; le porte pubblicate sono associate a `localhost`. Ogni API
consente CORS soltanto dall'origine esatta `http://localhost:8080`, configurata
tramite `CORS_ALLOWED_ORIGIN` (una sola origine `http(s)://host[:porta]`, validata all'avvio) e limitata ai percorsi `/api/**`. Il frontend è
servito da un container Nginx che distribuisce soltanto i file statici, senza
funzioni di reverse proxy. HTTPS è
previsto per un eventuale ambiente distribuito reale, senza configurare
certificati tra i container nella prima versione.

Le chiamate interne sono sincrone e usano credenziali tecniche distinte,
fornite tramite variabili d'ambiente e inviate nell'intestazione
`X-Credenziale-Servizio`. Booking e Race verificano presso User Service la
credenziale opaca dell'utente per ogni richiesta protetta; Race recupera da
Booking i dati delle gare e da User i nomi pubblici necessari ai risultati.
Booking richiede a User i nomi pubblici per l'elenco amministrativo delle
prenotazioni.
Le chiamate interne transitano sulla rete Docker privata e le relative API
richiedono la credenziale tecnica del servizio; le porte pubblicate sono
limitate a `localhost`. Un servizio dipendente non raggiungibile produce
`503`, senza autorizzare la richiesta o confermare un'operazione non
completata.

Spring Security protegge gli endpoint e applica le autorizzazioni in base al
ruolo verificato dallo User Service. Le password sono memorizzate con BCrypt;
il token opaco di accesso viene generato con `SecureRandom`, ha durata di
otto ore e viene conservato soltanto come hash SHA-256. È attiva una sola
sessione per account e il logout invalida soltanto il token ricevuto. JWT,
refresh token e archivi di sessione aggiuntivi non sono necessari per la
prima versione.

## Agenda condivisa e coordinamento

Sessioni e gare usano gli stessi tracciati. Booking Service è proprietario
dell'intera programmazione: crea in un'unica transazione la gara e la relativa
occupazione del tracciato, verificando che il tracciato sia attivo, la
capienza valida e l'assenza di sovrapposizioni. Sessioni e gare competono così
sulla stessa agenda nel medesimo database; non servono scritture distribuite,
stati tecnici o una saga.

Race Service recupera i dati di programmazione da Booking tramite REST e
conserva soltanto l'identificativo esterno della gara. Per serializzare
iscrizioni concorrenti, crea un riferimento locale univoco alla gara e ne
blocca la riga durante il controllo dei posti e l'inserimento o la riattivazione
dell'iscrizione. La programmazione delle gare non è modificabile nel backlog,
quindi non è necessaria una sincronizzazione di aggiornamenti tra i database.

Il Booking Service applica la stessa strategia transazionale alle
prenotazioni delle sessioni. Annullamenti, riattivazioni, modifiche di
capienza e disattivazioni bloccano le righe autorevoli coinvolte, con un
ordine di lock coerente. La disattivazione di un tracciato è rifiutata se
esistono sessioni o gare future.

## Separazione dei dati

Ogni microservizio mantiene i propri dati e non usa chiavi esterne verso il
database di un altro servizio. Prenotazioni e iscrizioni conservano
l'identificativo opaco dell'utente; Race conserva l'identificativo della gara
assegnato da Booking in un riferimento locale usato per il locking. Booking
mantiene invece le relazioni interne tra tracciati, occupazioni e gare.

La configurazione scelta è un'unica istanza MySQL con tre database separati:
`user_db`, `booking_db` e `race_db`. Questo semplifica l'avvio locale
e la CI senza condividere gli schemi: ogni servizio usa soltanto il proprio
database e i propri dati. Le tabelle, le chiavi e i vincoli sono descritti nel
documento [Dati e contratti REST](api.md).

## Motivazioni

La suddivisione in User, Booking e Race segue le aree funzionali del backlog e
assegna a ciascun servizio la responsabilità delle proprie regole e dei propri
dati. Separare gli utenti, le attività prenotabili e le competizioni rende
espliciti i confini di responsabilità e permette di sviluppare e testare tali
aree in modo indipendente.

La separazione comporta più processi da avviare, API da versionare e
configurazione distribuita. Le responsabilità sono quindi mantenute semplici:
Booking possiede sia l'agenda sia la programmazione delle gare, evitando
coordinamento transazionale tra Booking e Race.

| Alternativa non adottata | Motivo |
| --- | --- |
| Monolite modulare | Sarebbe più semplice da avviare e distribuire, ma non manterrebbe la separazione in tre servizi scelta per le aree funzionali del progetto. |
| API Gateway | Per tre servizi, l'accesso diretto dal frontend è sufficiente; un gateway aggiungerebbe configurazione e un ulteriore componente da mantenere. |
| Saga persistente | La creazione della gara e dell'occupazione avviene nel Booking Service, nella stessa transazione locale. |
| Message broker | I flussi del backlog non richiedono elaborazioni asincrone tra servizi; le chiamate REST dirette sono sufficienti. |
| JWT, OAuth2, Redis o mTLS | Le sessioni opache e le credenziali tecniche distinte soddisfano i requisiti senza introdurre un emettitore di token, un archivio aggiuntivo o gestione di certificati. |

## Struttura Maven

La repository sarà un progetto Maven multi-modulo con un POM aggregatore alla
radice (`packaging` `pom`) e tre moduli applicativi indipendenti:
`user-service`, `booking-service` e `race-service`. Ogni modulo sarà
un'applicazione Spring Boot eseguibile, con configurazione, dipendenze e test
propri; il frontend resterà separato dai moduli Java. Le versioni delle
dipendenze Spring saranno gestite centralmente dal progetto radice. Non ci
sarà un modulo condiviso per entità di dominio, per evitare che i servizi
dipendano dai modelli interni gli uni degli altri.

## Versioni, porte e configurazione locale

Per mantenere un ambiente comune, tutti i moduli Java useranno Java 21,
Spring Boot 4.2.0 e la stessa versione di MySQL 8.4.13 LTS. Java 21 è già
impostato nel POM e nella CI del repository. La versione Spring Boot sarà
definita una sola volta nel POM radice; le versioni del driver MySQL e di
Flyway saranno gestite dal suo dependency management per evitare
disallineamenti tra moduli.

In Docker Compose ogni servizio Spring ascolterà sulla porta interna `8080`;
le porte esposte solo su `localhost` saranno:

| Componente | Porta locale | Porta nel container |
| --- | ---: | ---: |
| Frontend web | `8080` | `8080` |
| User Service | `8081` | `8080` |
| Booking Service | `8082` | `8080` |
| Race Service | `8083` | `8080` |
| MySQL | `3307` | `3306` |

Ogni servizio espone tramite Spring Boot Actuator soltanto l'endpoint di
health `/actuator/health` (stato `UP`/`DOWN`, senza dettagli), usato dal
`HEALTHCHECK` della rispettiva immagine Docker.

Tra container si useranno i nomi DNS `user-service`, `booking-service`,
`race-service` e `mysql`, con le rispettive porte interne; le chiamate dei
servizi non useranno `localhost`.

La demo attuale usa già la porta `8080`; la CI costruisce la relativa
immagine e verifica l'endpoint `/health` su quella porta. La sostituzione
della demo con il frontend va coordinata con l'aggiornamento di questi
passaggi della pipeline nella stessa modifica, mantenendo i controlli su
`Main`.

Flyway gestirà lo schema con migrazioni SQL versionate, conservate
separatamente in ciascun modulo in `src/main/resources/db/migration`. Ogni
servizio applicherà le migrazioni soltanto al proprio database all'avvio.
L'inizializzazione MySQL creerà i tre database e gli account dedicati; le
applicazioni useranno ciascuna il proprio account, senza credenziali
amministrative.

Docker Compose imposterà le proprietà Spring per ogni modulo in questo modo:

| Modulo | `SPRING_DATASOURCE_URL` | Username e password |
| --- | --- | --- |
| `user-service` | `jdbc:mysql://mysql:3306/user_db` | `USER_DB_USERNAME`, `USER_DB_PASSWORD` |
| `booking-service` | `jdbc:mysql://mysql:3306/booking_db` | `BOOKING_DB_USERNAME`, `BOOKING_DB_PASSWORD` |
| `race-service` | `jdbc:mysql://mysql:3306/race_db` | `RACE_DB_USERNAME`, `RACE_DB_PASSWORD` |

Le configurazioni locali saranno fornite tramite `.env`, escluso dal
controllo versione; `.env.example` conterrà solo nomi e valori segnaposto.
Il file `.env` conterrà porte e credenziali; Docker Compose assegnerà a ogni
container i valori `SPRING_DATASOURCE_USERNAME` e
`SPRING_DATASOURCE_PASSWORD` riferiti al suo database.

| Variabile | Uso |
| --- | --- |
| `USER_SERVICE_HOST_PORT`, `BOOKING_SERVICE_HOST_PORT`, `RACE_SERVICE_HOST_PORT`, `MYSQL_HOST_PORT` | Porte locali pubblicate; valori predefiniti `8081`, `8082`, `8083` e `3307`. |
| `MYSQL_ROOT_PASSWORD` | Solo inizializzazione locale del container MySQL; mai usata dalle applicazioni. |
| `USER_DB_USERNAME`, `USER_DB_PASSWORD`, `BOOKING_DB_USERNAME`, `BOOKING_DB_PASSWORD`, `RACE_DB_USERNAME`, `RACE_DB_PASSWORD` | Account applicativi, ciascuno limitato al proprio database. |
| `USER_SERVICE_URL`, `BOOKING_SERVICE_URL` | Indirizzi interni usati dai servizi chiamanti, con i nomi DNS Docker. |
| `BOOKING_SERVICE_INTERNAL_KEY`, `RACE_SERVICE_INTERNAL_KEY` | Credenziali tecniche distinte; User Service autorizza Booking e Race, mentre Booking autorizza Race. |
| `CORS_ALLOWED_ORIGIN` | Origine esatta `http://localhost:8080`, autorizzata dalle tre API. |

`SERVER_PORT` resterà `8080` in tutti i container. Le chiavi e le password
reali saranno presenti soltanto nel `.env` locale e non nei file versionati.
