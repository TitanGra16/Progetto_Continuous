# Progetto Continuous - CI/CD

Repository per il corso **Continuous Integration and Development** dell'Università degli Studi dell'Aquila (prof. Tiziano Lombardi).

Il progetto è **Kart Play**, un'applicazione a microservizi per gestire tracciati, sessioni, prenotazioni e gare di kart. Descrizione e requisiti sono in [docs/progetto.md](docs/progetto.md).

## Il gruppo

- Giuseppe Maglione
- Marco Marinanza
- Francesco Patricelli
- Davide Benignetti

Lavoriamo tutti sullo stesso repository, senza branch personali fissi. Usiamo un processo Agile con organizzazione **Kanban**. Il Product Backlog e la pianificazione settimanale sono su Excel; le attività operative sono gestite con GitHub Issues e il loro stato ufficiale è nel [GitHub Project](https://github.com/users/TitanGra16/projects/6/views/1).

## Documentazione

Abbiamo suddiviso la documentazione del progetto
in più file per rendere più semplice la consultazione.

| Documento | Contenuto |
| --- | --- |
| [Progetto](docs/progetto.md) | Descrizione, obiettivi e requisiti |
| [Processo di sviluppo](docs/processo-sviluppo.md) | Metodo di lavoro e pianificazione |
| [Workflow del team](docs/team-workflow.md) | Gestione delle attività e delle Pull Request |
| [Architettura](docs/architecture.md) | Microservizi e scelte tecnologiche |
| [Scelte tecnologiche](docs/scelte-tecnologiche.md) | Tecnologie utilizzate e motivazioni |
| [API](docs/api.md) | Endpoint REST e modello dei dati |
| [Continuous Integration](docs/ci-cd.md) | Pipeline e test automatici |
| [DevSecOps](docs/devsecops.md) | Sicurezza e gestione dell'applicazione |
| [Debito tecnico](docs/debito-tecnico.md) | Problemi individuati e interventi effettuati |
| [Resoconto](docs/resoconto.md) | Risultati degli sprint e verifiche |
| [Contributi](CONTRIBUTING.md) | Istruzioni per collaborare al progetto |

## Flusso di lavoro (in breve)

1. Pianifichiamo la settimana su Excel, scegliendo le user stories dal Product Backlog.
2. Creiamo una **Issue** per ciascuna attività operativa e seguiamo il suo stato nel Project: Backlog, Ready, In Progress, In Review, Done.
3. Creiamo un branch temporaneo da `Main`, sviluppiamo e apriamo una **Pull Request** verso `Main`.
4. Un altro componente revisiona la PR e la CI deve essere verde. Se la PR completa l'Issue, la colleghiamo con `Closes #numero`.
5. Integriamo con **Squash and merge**; il branch remoto viene eliminato automaticamente.

I limiti organizzativi della board sono 4 elementi in In Progress e 4 in In Review; non sono blocchi tecnici né limiti alle assegnazioni. Per il flusso completo e le regole operative, vedere [CONTRIBUTING.md](CONTRIBUTING.md), [processo di sviluppo](docs/processo-sviluppo.md) e [workflow del team](docs/team-workflow.md).

## Cartelle principali

```text
.github/
  ISSUE_TEMPLATE/   Modelli per aprire le Issues
  workflows/        Pipeline GitHub Actions
docs/               Appunti di progetto, scelte e criteri del professore
user-service/       Microservizio Spring Boot User Service (con Dockerfile)
booking-service/    Microservizio Spring Boot Booking Service (con Dockerfile)
race-service/       Microservizio Spring Boot Race Service (con Dockerfile)
frontend/           Struttura comune del frontend web (HTML, CSS e JavaScript)
mysql/init/         Script di inizializzazione di MySQL (database e account dei servizi)
.env.example        Esempio delle variabili locali (copiare in .env, escluso da Git)

pom.xml             POM principale del progetto Maven multi-modulo
mvnw, mvnw.cmd      Maven Wrapper per Linux/macOS e Windows (configurazione in .mvn/wrapper/)
.gitattributes      Fine riga coerenti tra Windows e Linux per gli script
scripts/            Smoke test usato in locale e nella CI
compose.yaml        Avvio di tutta l'applicazione con Docker Compose
```

L'architettura è descritta in [docs/architecture.md](docs/architecture.md), il frontend in [frontend/README.md](frontend/README.md).

## Avviare Kart Play

Serve solo **Docker** acceso. La prima volta copiate `.env.example` in `.env` e cambiate i valori segnaposto, poi:

```bash
docker compose up -d --build --wait
bash scripts/smoke-test.sh
```

Compose avvia MySQL, aspetta che sia pronto e poi fa partire i tre servizi; il frontend non dipende dal database. `--wait` termina quando tutti i container sono `healthy`. La prima build richiede alcuni minuti. Su Windows lo smoke test si lancia da Git Bash.

| Componente | Indirizzo |
| --- | --- |
| Frontend | <http://localhost:8080> |
| User Service | <http://localhost:8081> |
| Booking Service | <http://localhost:8082> |
| Race Service | <http://localhost:8083> |
| MySQL | `localhost:3307` |

Lo smoke test controlla lo stato dei servizi e il frontend, poi registra un cliente di prova: a ogni esecuzione resta un utente `smoke-...@example.com` nel database locale.

```bash
docker compose logs user-service   # log di un servizio
docker compose down                # ferma tutto, i dati restano
docker compose down -v             # ferma tutto e cancella anche i dati
```

Le porte si cambiano nel `.env`; se cambiate quelle dei servizi vanno aggiornati anche `frontend/js/config.js` e `frontend/nginx.conf`.

## Compilare ed eseguire i test

Servono una **JDK 21** (con `JAVA_HOME` impostato) e Docker acceso. Maven non va installato, ci pensa il **Maven Wrapper**:

```bash
./mvnw clean verify        # Linux e macOS
.\mvnw.cmd clean verify    # Windows
```

### Immagini Docker dei microservizi

Ogni microservizio ha un proprio `Dockerfile` nella sua cartella (`user-service/Dockerfile`, `booking-service/Dockerfile`, `race-service/Dockerfile`). La build è multi-stage: compila il modulo con JDK 21 e Maven Wrapper, poi copia soltanto il JAR in un'immagine con la sola JRE 21, eseguita da un utente senza privilegi. Il contesto di build è la **radice** della repository, perché servono il Maven Wrapper e il POM principale. La prima build scarica le dipendenze e richiede alcuni minuti.

**I test non vengono eseguiti durante `docker build`** (opzione `-DskipTests`, decisa dal gruppo): vengono compilati ma si eseguono **prima**, con `mvnw clean verify`. I test di integrazione con Testcontainers dovranno infatti avviare un container MySQL, cosa che non è possibile dentro la build di un'immagine. L'ordine corretto è quindi:

1. `./mvnw clean verify` (su Windows `mvnw.cmd clean verify`): compila ed esegue tutti i test;
2. `docker build` delle immagini, senza ripetere i test;
3. avvio dei container e controllo del loro stato di salute.

La CI segue lo stesso ordine. Di solito basta Docker Compose; per costruire e provare una singola immagine:

```bash
docker build -f user-service/Dockerfile -t kartplay/user-service:0.1.0-SNAPSHOT .
docker build -f booking-service/Dockerfile -t kartplay/booking-service:0.1.0-SNAPSHOT .
docker build -f race-service/Dockerfile -t kartplay/race-service:0.1.0-SNAPSHOT .
```

Nel container ogni servizio ascolta sulla porta interna `8080`; la porta sull'host si sceglie con `-p` ed è pubblicata soltanto su `127.0.0.1` (vedere [docs/architecture.md](docs/architecture.md)):

```bash
docker run --rm -d --name user-service -p 127.0.0.1:8081:8080 kartplay/user-service:0.1.0-SNAPSHOT
docker run --rm -d --name booking-service -p 127.0.0.1:8082:8080 kartplay/booking-service:0.1.0-SNAPSHOT
docker run --rm -d --name race-service -p 127.0.0.1:8083:8080 kartplay/race-service:0.1.0-SNAPSHOT
```

Per controllare l'avvio e arrestare i container:

```bash
docker logs user-service      # deve comparire "Started UserServiceApplication"
docker stop user-service booking-service race-service
```

`docker stop` invia il segnale di arresto e Spring Boot termina in modo ordinato (graceful shutdown).

**Avvio non significa disponibilità.** Che il container sia partito non garantisce che il servizio risponda. Ogni servizio espone, tramite Spring Boot Actuator, soltanto l'endpoint di health `/actuator/health`, che risponde con lo stato `UP` e i nomi dei gruppi `liveness` e `readiness`, senza dettagli interni; gli altri endpoint di Actuator non sono esposti. Il `Dockerfile` contiene un `HEALTHCHECK` che interroga questo endpoint, quindi Docker mostra lo stato del container:

```bash
curl http://localhost:8081/actuator/health     # {"groups":["liveness","readiness"],"status":"UP"}
docker ps --format "{{.Names}}: {{.Status}}"   # ... (healthy) dopo l'avvio
```

L'endpoint di health indica che l'applicazione è avviata e risponde; include anche la connessione al database: se MySQL non è raggiungibile lo stato diventa `DOWN` (HTTP 503) e il container risulta `unhealthy`. Il `HEALTHCHECK` considera sano il container solo se la risposta contiene lo stato `UP` (Actuator risponde con codice 200 anche per stati come `UNKNOWN`). Le API accettano richieste dal browser (CORS) soltanto dall'origine `http://localhost:8080`, modificabile con la variabile `CORS_ALLOWED_ORIGIN`: deve essere **una sola** origine nella forma `http(s)://host[:porta]`, senza liste, caratteri jolly o percorsi, altrimenti il servizio non si avvia.

### Database MySQL

I tre servizi usano un'unica istanza **MySQL 8.4.13** con tre database separati, `user_db`, `booking_db` e `race_db`; ogni servizio accede soltanto al proprio, con un proprio account (vedere [docs/architecture.md](docs/architecture.md) e il modello dati in [docs/api.md](docs/api.md)).

- **Schema:** lo creano solo le migrazioni **Flyway** di ciascun modulo, in `src/main/resources/db/migration`, applicate all'avvio del servizio. Hibernate non modifica le tabelle (`ddl-auto=validate`). Una nuova modifica dello schema si aggiunge con un **nuovo file** (`V2__descrizione.sql`, `V3__...`) e non modificando quelli già integrati; la numerazione è indipendente per servizio e va controllata su `Main` prima del merge.
- **Database e account:** li crea `mysql/init/01-crea-database.sh`, montato da Compose nel container MySQL. Lo script legge nomi e password dal file `.env` e viene eseguito **solo al primo avvio del volume**: dopo aver cambiato le credenziali serve `docker compose down -v` (cancella anche i dati).
- **Configurazione locale:** copiare `.env.example` in `.env` e sostituire i valori segnaposto. Il file `.env` è escluso da Git e non va mai condiviso.
- **Dati dimostrativi:** alcuni tracciati di esempio (uno disattivato) sono in `booking-service/src/main/resources/db/demo` e vengono caricati solo con il profilo Spring `demo`, attivo in `compose.yaml`.
- **Fuso orario:** date e orari sono salvati sempre in UTC.

Per avviare un servizio dall'IDE senza Docker Compose, i valori predefiniti puntano a MySQL su `localhost:3307`; basta impostare la password del suo account, per esempio:

```bash
SPRING_DATASOURCE_PASSWORD=<password di BOOKING_DB_PASSWORD nel .env> ./mvnw -pl booking-service spring-boot:run
```

**Test:** `./mvnw clean verify` avvia automaticamente, tramite **Testcontainers**, un MySQL 8.4.13 temporaneo su cui applica le migrazioni: per eseguire i test **Docker deve essere attivo**. Per questo i test non vengono eseguiti durante `docker build` (vedere sopra).

### Immagine Docker del frontend

Il frontend ha un proprio `frontend/Dockerfile` basato su **Nginx** (immagine `nginx-unprivileged`, utente non root), usato **soltanto per servire i file statici**: non fa da reverse proxy e il browser chiama direttamente le API dei servizi. Il contesto di build è la cartella `frontend/`. La porta 8080 deve essere libera:

```bash
docker build -t kartplay/frontend:0.1.0-SNAPSHOT frontend
docker run --rm -d --name frontend -p 127.0.0.1:8080:8080 kartplay/frontend:0.1.0-SNAPSHOT
docker stop frontend
```

Poi aprire <http://localhost:8080/>. Dettagli in [frontend/README.md](frontend/README.md).

Questi comandi **non pubblicano nulla online**: l'applicazione resta sul proprio computer.

## Continuous Integration

In `.github/workflows/ci.yml` c'è una pipeline che si avvia quando apriamo o aggiorniamo una Pull Request verso `Main` e dopo i push su `Main` (per esempio dopo un merge). Fa queste prove:

- esegue build e test Java con il Maven Wrapper per tutti i moduli e salva i report dei test;
- costruisce con Docker Compose le immagini dei tre microservizi e del frontend, con lo SHA del commit come tag;
- avvia tutta l'applicazione e lancia lo smoke test `scripts/smoke-test.sh`.

Per ora non facciamo deploy automatici e non pubblichiamo immagini Docker.
