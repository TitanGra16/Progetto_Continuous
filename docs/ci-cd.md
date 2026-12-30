# Continuous Integration di Kart Play

## Qual è la differenza?

- **Continuous Integration (CI):** quando integriamo codice, una pipeline prova automaticamente a compilarlo e testarlo.
- **Continuous Delivery:** preparare continuamente una versione pronta per la consegna; un deploy automatico in staging è un bonus nel documento del professore.

## Cosa fa il file `.github/workflows/ci.yml`

1. La pipeline parte quando apriamo o aggiorniamo una Pull Request verso `Main` e dopo ogni push su `Main`. Possiamo anche avviarla manualmente da GitHub Actions.
2. Prepara Java 21.
3. Crea il file `.env` copiando `.env.example`: sono valori fittizi, validi solo per quella esecuzione.
4. Esegue `./mvnw --batch-mode --no-transfer-progress -T 3 clean verify` dalla radice: compila i tre microservizi e lancia i test. I test avviano un MySQL temporaneo con Testcontainers.
5. Salva i report dei test come artifact `report-test`, scaricabile dalla pagina dell'esecuzione anche quando un test fallisce.
6. Costruisce le immagini dei microservizi e del frontend con `docker compose build`, usando lo SHA del commit come tag (nelle Pull Request è quello del merge di prova creato da GitHub). I test non vengono ripetuti qui, perché sono già passati al punto 4.
7. Avvia MySQL, i microservizi e il frontend tramite `docker compose up -d --wait --wait-timeout 180`. La pipeline aspetta che i container siano pronti, con un tempo massimo di attesa di 180 secondi.
8. Lancia `scripts/smoke-test.sh`: controlla i tre servizi e il frontend e prova una registrazione vera, che passa dall'API al database.
9. Se qualcosa va in errore, stampa lo stato e i log dei container.

Il parametro `-T 3` permette a Maven di eseguire i moduli
in parallelo. Abbiamo introdotto questa configurazione con
l'obiettivo di ridurre i tempi di esecuzione della build.

Utilizziamo il Maven Wrapper per eseguire la stessa versione
di Maven sia in locale sia su GitHub Actions.

Abbiamo organizzato la pipeline in un unico job, in modo da eseguire i passaggi in ordine. Se la compilazione o i test falliscono, la costruzione delle immagini Docker non viene eseguita. Il salvataggio dei report viene comunque tentato, anche in caso di errore. Se un passaggio fallisce, la pipeline prova inoltre a mostrare lo stato e i log dei container per aiutarci a individuare il problema. Il Compose è lo stesso che usiamo in locale, quindi la CI prova la configurazione vera.

Per la consegna si usa la stessa variabile dei tag, per esempio `IMAGE_TAG=1.0.0 docker compose build`.

Dopo aver integrato una PR, il push su `Main` avvia nuovamente la CI: è l'evento che ci interessa mostrare per il punto 18.

## Test automatici

Durante lo sviluppo abbiamo utilizzato diverse tipologie
di test.

### Test unitari

I test unitari ci permettono di verificare il comportamento
di una singola parte del codice.

Un esempio è RegistrazioneValidatorTests, presente
nello User Service.

In questo caso controlliamo che i dati inseriti durante
la registrazione vengano validati correttamente.

Ad esempio, verifichiamo che gli spazi iniziali e finali
vengano rimossi e che l'indirizzo email venga convertito
in minuscolo.

Per questi controlli non è necessario avviare il database
o l'intera applicazione.

### Test di integrazione

Per verificare il funzionamento di più componenti insieme
utilizziamo Spring Boot e Testcontainers.

Testcontainers avvia un database MySQL temporaneo sul quale
vengono applicate le migrazioni Flyway.

In questo modo possiamo verificare anche il salvataggio
e il recupero dei dati.

### Test di concorrenza

Per le prenotazioni abbiamo verificato anche il caso
in cui più clienti provano a prenotare contemporaneamente
gli ultimi posti disponibili.

Questi test servono a controllare che il numero delle
prenotazioni confermate non superi la capienza prevista.

### Smoke test

Dopo la costruzione delle immagini Docker, la pipeline
avvia l'applicazione tramite Docker Compose.

Lo script scripts/smoke-test.sh controlla che i tre servizi
e il frontend rispondano correttamente.

Viene inoltre effettuata una registrazione di prova
per verificare il funzionamento di una richiesta reale.

## Versionamento delle immagini Docker

Per ogni esecuzione della pipeline utilizziamo lo SHA
del commit come tag delle immagini Docker.

In questo modo possiamo risalire alla versione del codice
utilizzata per costruire ciascuna immagine.

La variabile IMAGE_TAG viene impostata nel workflow
e utilizzata da Docker Compose.

Per la release finale prevediamo di utilizzare il tag 1.0.0.

## Report dei test

GitHub Actions salva i report generati da Maven
come artifact con il nome report-test.

I report possono essere scaricati dalla pagina
dell'esecuzione della pipeline e consultati per capire
quali test sono stati eseguiti e quali sono falliti.

## Dove vediamo il risultato?

Su GitHub nella scheda **Actions** e nella sezione dei controlli delle Pull Request.

## Perché GitHub Actions e non Jenkins?

Perché per un gruppo universitario con codice su GitHub è più immediato partire: non dobbiamo installare e mantenere un server Jenkins. Jenkins sarebbe utile da confrontare come alternativa, ma non ci serve implementarlo in parallelo.

## Cosa NON fa ancora

- Non pubblica immagini su registry.
- Non effettua deployment su server o cloud.
