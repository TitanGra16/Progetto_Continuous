# Contribuire al progetto

## Regole principali

- Non modificare direttamente `Main`.
- Usare un branch dedicato per ogni attività.
- Mantenere le modifiche piccole e pertinenti.
- Eseguire i test disponibili prima della Pull Request.
- Non inserire password, token o altri dati sensibili.

## Branch

Usare nomi brevi, minuscoli e separati da trattini:

```text
feature/nome-funzione
fix/nome-problema
test/nome-test
docs/nome-documento
ci/nome-pipeline
chore/nome-attivita
```

Esempio:

```bash
git switch Main
git pull --ff-only origin Main
git switch -c feature/user-service
```

## Commit

Scrivere messaggi chiari, usando uno dei seguenti prefissi:

```text
feat: nuova funzionalità
fix: correzione di un errore
test: modifica ai test
docs: modifica alla documentazione
ci: modifica alle pipeline
chore: manutenzione o configurazione
refactor: riorganizzazione del codice
```

Esempio:

```bash
git add percorso/del/file
git commit -m "feat: aggiunge servizio utenti"
git push -u origin feature/user-service
```

## Pull Request

Ogni modifica deve essere integrata tramite Pull Request verso `Main`.

Prima di aprirla:

- verificare il codice e i test;
- aggiornare la documentazione quando necessario;
- aggiornare il branch rispetto a `Main`;
- controllare di non aver incluso file o modifiche non pertinenti.

La Pull Request deve descrivere:

- cosa è stato modificato;
- come è stato verificato;
- eventuali limitazioni o configurazioni necessarie.

È richiesta almeno una code review prima del merge.

## Dopo il merge

```bash
git switch Main
git pull --ff-only origin Main
git branch -d feature/user-service
```

Per ulteriori dettagli, usare il [template della Pull Request](.github/pull_request_template.md).
