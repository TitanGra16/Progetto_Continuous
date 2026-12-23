# La nostra prima pipeline CI

## Qual è la differenza?

- **Continuous Integration (CI):** quando integriamo codice, una pipeline prova automaticamente a compilarlo e testarlo.
- **Continuous Delivery:** preparare continuamente una versione pronta per la consegna; un deploy automatico in staging è un bonus nel documento del professore.

## Cosa fa il file `.github/workflows/ci.yml`

1. Parte su Pull Request verso `Main` e push su `Main`.
2. Prepara Java 21.
3. Crea il file `.env` copiando `.env.example`: sono valori fittizi, validi solo per quella esecuzione.
4. Esegue `./mvnw clean verify` dalla radice: compila i tre microservizi e lancia i test. Usiamo il Maven Wrapper, così la CI ha la stessa versione di Maven dei nostri PC. I test avviano un MySQL temporaneo con Testcontainers.
5. Salva i report dei test come artifact `report-test`, scaricabile dalla pagina dell'esecuzione anche quando un test fallisce.
6. Costruisce le immagini dei microservizi e del frontend con `docker compose build`, usando lo SHA del commit come tag (nelle Pull Request è quello del merge di prova creato da GitHub). I test non vengono ripetuti qui, perché sono già passati al punto 4.
7. Avvia MySQL, i servizi e il frontend con `docker compose up --wait`, che aspetta gli health check.
8. Lancia `scripts/smoke-test.sh`: controlla i tre servizi e il frontend e prova una registrazione vera, che passa dall'API al database.
9. Se qualcosa va in errore, stampa lo stato e i log dei container.

È tutto in un unico job: i passi sono in ordine e se uno fallisce si salta al salvataggio dei report e alla stampa dei log. Il Compose è lo stesso che usiamo in locale, quindi la CI prova la configurazione vera.

Per la consegna si usa la stessa variabile dei tag, per esempio `IMAGE_TAG=1.0.0 docker compose build`.

Dopo aver integrato una PR, il push su `Main` avvia nuovamente la CI: è l'evento che ci interessa mostrare per il punto 18.

## Dove vediamo il risultato?

Su GitHub nella scheda **Actions** e nella sezione dei controlli delle Pull Request.

## Perché GitHub Actions e non Jenkins?

Perché per un gruppo universitario con codice su GitHub è più immediato partire: non dobbiamo installare e mantenere un server Jenkins. Jenkins sarebbe utile da confrontare come alternativa, ma non ci serve implementarlo in parallelo.

## Cosa NON fa ancora

- Non pubblica immagini su registry.
- Non effettua deployment su server o cloud.
