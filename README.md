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
user-service/       Microservizio Spring Boot User Service (scheletro iniziale)
booking-service/    Microservizio Spring Boot Booking Service (scheletro iniziale)
race-service/       Microservizio Spring Boot Race Service (scheletro iniziale)

pom.xml             POM principale del progetto Maven multi-modulo
mvnw, mvnw.cmd      Maven Wrapper per Linux/macOS e Windows (configurazione in .mvn/wrapper/)
.gitattributes      Fine riga coerenti tra Windows e Linux per gli script
Dockerfile          Immagine Docker dell'esempio
compose.yaml        Avvio locale con Docker Compose
```

I tre microservizi descritti in [docs/architecture.md](docs/architecture.md) sono per ora soltanto scheletri Spring Boot, senza funzionalità di dominio. Frontend e database non sono ancora presenti. La demo resta temporaneamente come modulo separato, finché i nuovi servizi e la nuova pipeline non saranno funzionanti e verificati.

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

Questi comandi **non pubblicano nulla online**: l'applicazione resta sul proprio computer.

## Continuous Integration

In `.github/workflows/ci.yml` c'è una pipeline che si avvia quando apriamo o aggiorniamo una Pull Request verso `Main` e dopo i push su `Main` (per esempio dopo un merge). Fa tre prove:

- esegue build e test Java con Maven per tutti i moduli (demo e tre microservizi);
- costruisce l'immagine Docker della demo;
- avvia il container della demo e controlla `/health`.

Per ora non facciamo deploy automatici e non pubblichiamo immagini Docker. Quando arriverà la traccia decideremo se servono altri controlli.
