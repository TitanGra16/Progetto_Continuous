# Progetto Continuous - CI/CD

Repository per il corso **Continuous Integration and Development** dell'Università degli Studi dell'Aquila (prof. Tiziano Lombardi).

Siamo ancora nella fase iniziale: **la traccia del progetto finale non è arrivata**. Per ora abbiamo preparato una base semplice per provare GitHub, Maven, i test, Docker e una pipeline CI. Il piccolo programma Java che trovate qui serve solo come esercizio e potrà essere sostituito quando sapremo cosa realizzare.

## Il gruppo

- Giuseppe Maglione
- Marco Marinanza
- Francesco Patricelli
- Davide Benignetti

Lavoriamo tutti sullo stesso repository, senza branch personali fissi. Le attività vengono decise insieme e organizzate con le **GitHub Issues**.

## Come lavoriamo (in breve)

1. Apriamo una **Issue** per il lavoro da fare (descrizione e criteri per considerarlo concluso).
2. Creiamo un branch da `Main`, ad esempio `feature/12-servizio-utenti` o `docs/15-requisiti`.
3. Lavoriamo sul branch, facciamo commit e lo pubblichiamo.
4. Apriamo una **Pull Request** verso `Main`, scrivendo `Closes #12` nella descrizione.
5. Un altro componente controlla la PR. Se i test passano, facciamo **Squash and merge**.
6. Eliminiamo il branch e passiamo alla prossima attività.

La guida con tutti i comandi e le regole è in **[CONTRIBUTING.md](CONTRIBUTING.md)**.

## Cartelle principali

```text
.github/
  ISSUE_TEMPLATE/   Modelli per aprire le Issues
  workflows/        Pipeline GitHub Actions
docs/               Appunti di progetto, scelte e criteri del professore
src/
  main/java/        Piccolo esempio Java
  test/java/        Unit test JUnit (struttura standard Maven)
  scripts/          Script utili per le prove

pom.xml             Build Maven
Dockerfile          Immagine Docker dell'esempio
compose.yaml        Avvio locale con Docker Compose
```

Non abbiamo ancora definito frontend, database o altri microservizi: li aggiungeremo solo se servono per la traccia.

## Provare l'esempio

Per compilare ed eseguire i test servono **JDK 21** e **Maven 3.9 o compatibile**.

```bash
mvn clean verify
java -jar target/continuous-demo-0.1.0.jar
```

Aprendo <http://localhost:8080/> compare un messaggio di prova. All'indirizzo <http://localhost:8080/health> compare `OK`. Per fermare il programma, premere `Ctrl+C`.

In alternativa, con **Docker** installato e avviato (prima fermare l'eventuale applicazione Java locale):

```bash
docker build -t continuous-demo:local .
docker run --rm -d --name continuous-demo -p 127.0.0.1:8080:8080 continuous-demo:local
```

Poi aprire <http://localhost:8080/health>: la risposta attesa è `OK`. Per verificare l'avvio e arrestare il container:

```bash
bash src/scripts/smoke-test.sh
docker stop continuous-demo
```

In alternativa, con **Docker Compose** installato, il file `compose.yaml` permette di avviare la stessa demo (prima fermare eventuali altre istanze sulla porta 8080):

```bash
docker compose up --build -d
bash src/scripts/smoke-test.sh
docker compose down
```

Su Linux, se Docker richiede privilegi amministrativi, anteporre `sudo` ai comandi `docker`. Docker Compose è facoltativo.

Questi comandi **non pubblicano nulla online**: l'applicazione resta sul proprio computer.

## Continuous Integration

In `.github/workflows/ci.yml` c'è una pipeline che si avvia quando apriamo o aggiorniamo una Pull Request verso `Main` e dopo i push su `Main` (per esempio dopo un merge). Fa tre prove:

- esegue build e test Java con Maven;
- costruisce l'immagine Docker;
- avvia il container e controlla `/health`.

Per ora non facciamo deploy automatici e non pubblichiamo immagini Docker. Quando arriverà la traccia decideremo se servono altri controlli.
