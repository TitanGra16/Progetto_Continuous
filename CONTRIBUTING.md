# Collaborare al progetto

Questa guida raccoglie le regole pratiche per contribuire al repository. Il processo Agile e l'organizzazione Kanban sono descritti in [docs/processo-sviluppo.md](docs/processo-sviluppo.md).

## Regole principali

1. Creiamo una **Issue per ogni attività operativa** e un branch temporaneo per svolgerla; non usiamo branch personali fissi.
2. Durante lo sviluppo ordinario non facciamo push diretti su `Main`: proponiamo le modifiche con una Pull Request verso `Main`.
3. Prima del merge è richiesta la review di almeno un altro componente e la CI deve essere verde.
4. Integriamo con **Squash and merge**. Il branch remoto viene eliminato automaticamente.
5. Se una modifica può interferire con il lavoro di un altro, ci coordiniamo prima.

Il branch stabile si chiama **`Main` con la M maiuscola**; non usiamo un branch `Develop`.

Queste sono regole concordate dal gruppo. La protezione di `Main` non è attiva nella repository privata per le limitazioni disponibili, quindi GitHub non le impone tecnicamente.

## Prima configurazione (una sola volta per PC)

Assicurarsi di avere Git e di essere autorizzati ad accedere alla repository. Poi:

```bash
git config --global user.name "Nome Cognome"
git config --global user.email "email-usata-su-github"
git clone https://github.com/TitanGra16/Progetto_Continuous.git
cd Progetto_Continuous
```

L'email può anche essere l'indirizzo `noreply` fornito da GitHub. Non condividiamo password o token.

## Esempio: completare una Issue

Mettiamo che la Issue **#12** chieda di aggiungere un endpoint.

### 1. Partire da Main aggiornato

Verificare prima di non avere modifiche locali non salvate:

```bash
git status
git switch Main
git pull --ff-only origin Main
```

### 2. Creare un branch nuovo

```bash
git switch -c feature/12-nuovo-endpoint
```

Nomi consigliati:

| Tipo di lavoro | Esempio |
| --- | --- |
| Nuova funzione | `feature/12-nuovo-endpoint` |
| Correzione | `fix/18-risposta-errore` |
| Test | `test/20-test-messaggi` |
| Pipeline | `ci/21-test-automatici` |
| Documentazione | `docs/25-architettura` |
| Configurazione | `chore/28-docker` |
| Refactoring | `refactor/29-pulizia-codice` |

Il numero è quello della Issue; usiamo minuscole e trattini, senza spazi.

### 3. Modificare, provare e fare commit

```bash
./mvnw clean verify    # su Windows (PowerShell): .\mvnw.cmd clean verify
git status
git diff
git add percorso/del/file
git commit -m "feat: aggiunge endpoint di prova"
```

`git add .` va bene solo se abbiamo controllato che **tutti** i file modificati siano pertinenti. Non bisogna caricare file di configurazione personali, password o cartelle generate come `target/`.

Tipi di commit: `feat`, `fix`, `test`, `docs`, `ci`, `chore`, `refactor`.

### 4. Pubblicare il branch

```bash
git push -u origin feature/12-nuovo-endpoint
```

Dopo il primo push, sullo stesso branch basta `git push`.

### 5. Aprire la Pull Request

Su GitHub: **Pull requests → New pull request**.

- Base: `Main`.
- Compare: `feature/12-nuovo-endpoint`.
- Scrivere cosa è cambiato e come è stato verificato.
- Inserire `Closes #12` solo se questa PR completa l'intera Issue; per un lavoro parziale non usare la chiusura automatica.
- Chiedere una review a un componente diverso dall'autore.

La CI deve risultare verde prima del merge.

### 6. Fare il merge

Se la PR è approvata, non ci sono conflitti e i controlli disponibili sono superati, usare **Squash and merge**. Non fare merge di codice rotto solo per chiudere una Issue.

Al termine eliminare il branch remoto tramite il pulsante GitHub, poi aggiornare il PC:

```bash
git switch Main
git pull --ff-only origin Main
git branch -d feature/12-nuovo-endpoint
```

Se il branch locale contiene ancora modifiche non integrate, `git branch -d` lo impedirà: fermarsi e verificare prima di forzare l'eliminazione.

## Se Main cambia mentre sto lavorando

Salvare prima le modifiche locali con un commit (oppure metterle temporaneamente da parte). Poi:

```bash
git switch feature/12-nuovo-endpoint
git fetch origin
git merge origin/Main
```

Se Git segnala conflitti:

1. Aprire i file interessati nell'editor.
2. Confrontare le due versioni e decidere cosa tenere.
3. Togliere i marcatori `<<<<<<<`, `=======`, `>>>>>>>`.
4. Ripetere i test.
5. Terminare il merge con `git add <file>` e `git commit` (se richiesto).
6. Pubblicare con `git push`.

**Non usare `git push --force` per risolvere i conflitti** e non cancellare il lavoro di un compagno senza parlarne.

## Product Backlog, Issues e Project

Il **Product Backlog** è organizzato su Excel per raccogliere user stories con ID, criteri di accettazione, priorità e stime. La traccia e i contenuti del backlog finale non sono ancora formalizzati. Anche gli obiettivi e le attività pianificate per la settimana sono organizzati su Excel. Non aggiungere stime o priorità all'Issue come sostituti dei dati del backlog.

Apriamo GitHub Issues per le attività operative, usando i modelli disponibili (attività, funzionalità e bug). Quando applicabile, riportiamo nell'Issue l'ID della user story Excel. La board privata [Progetto Continuous](https://github.com/users/TitanGra16/projects/6/views/1) è la fonte dello stato:

- **Backlog**: da pianificare; **Ready**: pronta; **In Progress**: in sviluppo; **In Review**: PR pronta per review; **Done**: completata.
- I limiti organizzativi sono 4 elementi in In Progress e 4 in In Review. Non sono limiti tecnici o alle assegnazioni.
- L'aggiunta di Issue aperte al Project, la chiusura e la riapertura sono automatizzate; gli altri passaggi di stato sono manuali.
- Le label principali sono `enhancement`, `bug`, `documentation`, `testing`, `ci-cd`, `infrastructure` e `technical-debt`.

Ogni Issue deve descrivere il lavoro e i risultati verificabili. Il Project, non il testo dell'Issue o un campo Iteration, è il riferimento per lo stato corrente.

## Cosa controllo quando faccio una review

- Il risultato corrisponde alla Issue?
- Ho capito il codice senza dover chiedere spiegazioni su ogni riga?
- Ci sono test, oppure è spiegato come è stato verificato?
- Ci sono file inutili, credenziali o modifiche fuori tema?
- La PR modifica solo quello che serve?

Se manca qualcosa, lasciare un commento chiaro e proporre la correzione. La review serve per migliorare il lavoro, non per dare voti tra noi.

## Prima di chiedere il merge

- [ ] Ho collegato la Issue con `Closes #numero` solo se la PR la completa interamente.
- [ ] Il lavoro è stato verificato localmente.
- [ ] La CI è verde.
- [ ] Ho controllato il diff e non ho inserito file personali.
- [ ] Ho aggiornato i documenti se ho cambiato comportamento o configurazione.
- [ ] Almeno un altro componente ha revisionato la PR.

Quando non sappiamo come fare qualcosa, lo scriviamo nella Issue e ne discutiamo. Meglio chiedere che rischiare di perdere il lavoro.
