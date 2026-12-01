# La nostra prima pipeline CI

## Qual è la differenza?

- **Continuous Integration (CI):** quando integriamo codice, una pipeline prova automaticamente a compilarlo e testarlo.
- **Continuous Delivery:** preparare continuamente una versione pronta per la consegna; un deploy automatico in staging è un bonus nel documento del professore.

## Cosa fa il file `.github/workflows/ci.yml`

1. Parte su Pull Request verso `Main` e push su `Main`.
2. Prepara Java 21.
3. Esegue `mvn clean verify` (compilazione + unit test).
4. Esegue `docker build` per controllare che l'immagine si costruisca.
5. Avvia il container e verifica che `/health` risponda `OK`.

Dopo aver integrato una PR, il push su `Main` avvia nuovamente la CI: è l'evento che ci interessa mostrare per il punto 18.

## Dove vediamo il risultato?

Su GitHub nella scheda **Actions** e nella sezione dei controlli delle Pull Request.

## Perché GitHub Actions e non Jenkins?

Perché per un gruppo universitario con codice su GitHub è più immediato partire: non dobbiamo installare e mantenere un server Jenkins. Jenkins sarebbe utile da confrontare come alternativa, ma non ci serve implementarlo in parallelo.

## Cosa NON fa ancora

- Non pubblica immagini su registry.
- Non effettua deployment su server o cloud.
- Non testa una vera applicazione a microservizi, perché dobbiamo ancora avere la traccia.
