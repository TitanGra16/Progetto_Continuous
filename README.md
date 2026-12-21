# Progetto Continuous - CI/CD

Repository per il corso **Continuous Integration and Development** dell'Università degli Studi dell'Aquila (prof. Tiziano Lombardi).

Siamo ancora nella fase iniziale: **la traccia del progetto finale e il backlog non sono ancora formalizzati**. La base attuale serve a provare GitHub, Maven, i test, Docker e una pipeline CI. Il piccolo programma Java è solo un esempio e non definisce l'architettura o i requisiti del progetto finale.

## Il gruppo

- Giuseppe Maglione
- Marco Marinanza
- Francesco Patricelli
- Davide Benignetti

Lavoriamo tutti sullo stesso repository, senza branch personali fissi. Usiamo un processo Agile con organizzazione **Kanban**. Il Product Backlog e la pianificazione settimanale sono su Excel; le attività operative sono gestite con GitHub Issues e il loro stato ufficiale è nel [GitHub Project](https://github.com/users/TitanGra16/projects/6/views/1).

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
demo/               Modulo Maven temporaneo con il piccolo esempio Java
  pom.xml           Build Maven della demo
  src/main/java/    Piccolo esempio Java
  src/test/java/    Unit test JUnit (struttura standard Maven)
  src/scripts/      Script utili per le prove
user-service/       Microservizio Spring Boot User Service (scheletro iniziale, con Dockerfile)
booking-service/    Microservizio Spring Boot Booking Service (scheletro iniziale, con Dockerfile)
race-service/       Microservizio Spring Boot Race Service (scheletro iniziale, con Dockerfile)
frontend/           Struttura comune del frontend web (HTML, CSS e JavaScript)
mysql/init/         Script di inizializzazione di MySQL (database e account dei servizi)
.env.example        Esempio delle variabili locali (copiare in .env, escluso da Git)

pom.xml             POM principale del progetto Maven multi-modulo
mvnw, mvnw.cmd      Maven Wrapper per Linux/macOS e Windows (configurazione in .mvn/wrapper/)
.gitattributes      Fine riga coerenti tra Windows e Linux per gli script
Dockerfile          Immagine Docker dell'esempio
compose.yaml        Avvio locale con Docker Compose
```

I tre microservizi descritti in [docs/architecture.md](docs/architecture.md) sono per ora soltanto scheletri Spring Boot, senza funzionalità di dominio. Il frontend contiene per ora soltanto la struttura comune (vedere [frontend/README.md](frontend/README.md)); lo schema del database MySQL è gestito con Flyway (vedere [Database MySQL](#database-mysql)). La demo resta temporaneamente come modulo separato, finché i nuovi servizi e la nuova pipeline non saranno funzionanti e verificati.

## Provare l'esempio

Per compilare ed eseguire i test serve una **JDK 21** (con `JAVA_HOME` impostato sulla JDK 21). Non è necessario installare Maven: il **Maven Wrapper** nella radice del progetto scarica e usa automaticamente Maven 3.9.11.

Su Linux o macOS:

```bash
./mvnw clean verify
java -jar demo/target/continuous-demo-0.1.0.jar
```

Su Windows (PowerShell o Prompt dei comandi):

```bat
mvnw.cmd clean verify
java -jar demo/target/continuous-demo-0.1.0.jar
```

In PowerShell il comando va scritto `.\mvnw.cmd clean verify`. Chi ha già Maven installato può usare anche `mvn clean verify`, ma il Wrapper garantisce a tutti la stessa versione.

Aprendo <http://localhost:8080/> compare un messaggio di prova. All'indirizzo <http://localhost:8080/health> compare `OK`. Per fermare il programma, premere `Ctrl+C`.

La stessa build produce anche i JAR dei tre microservizi, che si possono avviare singolarmente:

```bash
java -jar user-service/target/user-service-0.1.0-SNAPSHOT.jar        # porta 8081
java -jar booking-service/target/booking-service-0.1.0-SNAPSHOT.jar  # porta 8082
java -jar race-service/target/race-service-0.1.0-SNAPSHOT.jar        # porta 8083
```

La porta si può cambiare con la variabile d'ambiente `SERVER_PORT`. Per ora i servizi non espongono ancora endpoint applicativi.

In alternativa, con **Docker** installato e avviato (prima fermare l'eventuale applicazione Java locale):

```bash
docker build -t continuous-demo:local .
docker run --rm -d --name continuous-demo -p 127.0.0.1:8080:8080 continuous-demo:local
```

Poi aprire <http://localhost:8080/health>: la risposta attesa è `OK`. Per verificare l'avvio e arrestare il container:

```bash
bash demo/src/scripts/smoke-test.sh
docker stop continuous-demo
```

In alternativa, con **Docker Compose** installato, il file `compose.yaml` permette di avviare la stessa demo (prima fermare eventuali altre istanze sulla porta 8080):

```bash
docker compose up --build -d
bash demo/src/scripts/smoke-test.sh
docker compose down
```

Su Linux, se Docker richiede privilegi amministrativi, anteporre `sudo` ai comandi `docker`. Docker Compose è facoltativo.

### Immagini Docker dei microservizi

Ogni microservizio ha un proprio `Dockerfile` nella sua cartella (`user-service/Dockerfile`, `booking-service/Dockerfile`, `race-service/Dockerfile`). La build è multi-stage: compila il modulo con JDK 21 e Maven Wrapper, poi copia soltanto il JAR in un'immagine con la sola JRE 21, eseguita da un utente senza privilegi. Il contesto di build è la **radice** della repository, perché servono il Maven Wrapper e il POM principale. La prima build scarica le dipendenze e richiede alcuni minuti.

**I test non vengono eseguiti durante `docker build`** (opzione `-DskipTests`, decisa dal gruppo): vengono compilati ma si eseguono **prima**, con `mvnw clean verify`. I test di integrazione con Testcontainers dovranno infatti avviare un container MySQL, cosa che non è possibile dentro la build di un'immagine. L'ordine corretto è quindi:

1. `./mvnw clean verify` (su Windows `mvnw.cmd clean verify`): compila ed esegue tutti i test;
2. `docker build` delle immagini, senza ripetere i test;
3. avvio dei container e controllo del loro stato di salute.

La CI dovrà seguire lo stesso ordine (Issue #12).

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

L'endpoint di health indica che l'applicazione è avviata e risponde; include anche la connessione al database: se MySQL non è raggiungibile lo stato diventa `DOWN` (HTTP 503) e il container risulta `unhealthy`. Il `HEALTHCHECK` considera sano il container solo se la risposta contiene lo stato `UP` (Actuator risponde con codice 200 anche per stati come `UNKNOWN`). Le API accettano richieste dal browser (CORS) soltanto dall'origine `http://localhost:8080`, modificabile con la variabile `CORS_ALLOWED_ORIGIN`: deve essere **una sola** origine nella forma `http(s)://host[:porta]`, senza liste, caratteri jolly o percorsi, altrimenti il servizio non si avvia. Le immagini non sono ancora costruite dalla CI e non sono incluse in `compose.yaml`, che per ora avvia soltanto la demo.

### Database MySQL

I tre servizi usano un'unica istanza **MySQL 8.4.13** con tre database separati, `user_db`, `booking_db` e `race_db`; ogni servizio accede soltanto al proprio, con un proprio account (vedere [docs/architecture.md](docs/architecture.md) e il modello dati in [docs/api.md](docs/api.md)).

- **Schema:** lo creano solo le migrazioni **Flyway** di ciascun modulo, in `src/main/resources/db/migration`, applicate all'avvio del servizio. Hibernate non modifica le tabelle (`ddl-auto=validate`). Una nuova modifica dello schema si aggiunge con un **nuovo file** (`V2__descrizione.sql`, `V3__...`) e non modificando quelli già integrati; la numerazione è indipendente per servizio e va controllata su `Main` prima del merge.
- **Database e account:** li crea `mysql/init/01-crea-database.sh`, da montare in `/docker-entrypoint-initdb.d` del container MySQL. Lo script legge nomi e password dal file `.env` e viene eseguito **solo al primo avvio del volume**: dopo aver cambiato le credenziali serve `docker compose down -v` (cancella anche i dati).
- **Configurazione locale:** copiare `.env.example` in `.env` e sostituire i valori segnaposto. Il file `.env` è escluso da Git e non va mai condiviso.
- **Dati dimostrativi:** alcuni tracciati di esempio (uno disattivato) sono in `booking-service/src/main/resources/db/demo` e vengono caricati solo con il profilo Spring `demo` (`SPRING_PROFILES_ACTIVE=demo`).
- **Fuso orario:** date e orari sono salvati sempre in UTC.

Per avviare un servizio dall'IDE senza Docker Compose, i valori predefiniti puntano a MySQL su `localhost:3307`; basta impostare la password del suo account, per esempio:

```bash
SPRING_DATASOURCE_PASSWORD=<password di BOOKING_DB_PASSWORD nel .env> ./mvnw -pl booking-service spring-boot:run
```

**Test:** `./mvnw clean verify` avvia automaticamente, tramite **Testcontainers**, un MySQL 8.4.13 temporaneo su cui applica le migrazioni: per eseguire i test **Docker deve essere attivo**. Per questo i test non vengono eseguiti durante `docker build` (vedere sopra).

### Immagine Docker del frontend

Il frontend ha un proprio `frontend/Dockerfile` basato su **Nginx** (immagine `nginx-unprivileged`, utente non root), usato **soltanto per servire i file statici**: non fa da reverse proxy e il browser chiama direttamente le API dei servizi. Il contesto di build è la cartella `frontend/`. La porta 8080 deve essere libera (fermare prima la demo, se avviata):

```bash
docker build -t kartplay/frontend:0.1.0-SNAPSHOT frontend
docker run --rm -d --name frontend -p 127.0.0.1:8080:8080 kartplay/frontend:0.1.0-SNAPSHOT
docker stop frontend
```

Poi aprire <http://localhost:8080/>. Dettagli in [frontend/README.md](frontend/README.md).

Questi comandi **non pubblicano nulla online**: l'applicazione resta sul proprio computer.

## Continuous Integration

In `.github/workflows/ci.yml` c'è una pipeline che si avvia quando apriamo o aggiorniamo una Pull Request verso `Main` e dopo i push su `Main` (per esempio dopo un merge). Fa tre prove:

- esegue build e test Java con Maven per tutti i moduli (demo e tre microservizi);
- costruisce l'immagine Docker della demo;
- avvia il container della demo e controlla `/health`.

Per ora non facciamo deploy automatici e non pubblichiamo immagini Docker. Quando arriverà la traccia decideremo se servono altri controlli.
