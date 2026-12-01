# Come lavoriamo insieme

Questa guida è per tutti e quattro. Non dobbiamo usare Git in modo complicato: l'importante è non perdere le modifiche degli altri e riuscire a capire cosa è stato fatto.

## Regole principali

1. **Una Issue per ogni attività**: serve a spiegare cosa fare e come capire se è finita.
2. **Un branch per ogni attività**, non uno per ogni persona.
3. **Niente push diretti su `Main`** durante il normale sviluppo.
4. **Una Pull Request** per proporre il lavoro finito.
5. **Una revisione da un compagno** prima del merge.
6. **Squash and merge** per integrare il lavoro in `Main`.
7. Branch eliminato dopo il merge, così la repository resta ordinata.
8. Se un cambiamento può interferire col lavoro di un altro, ci sentiamo prima.

Il branch si chiama **`Main` con la M maiuscola** nella repository che stiamo usando.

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
mvn clean verify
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
- Inserire nella descrizione `Closes #12` per chiudere automaticamente la Issue quando la PR viene integrata nel branch predefinito.
- Chiedere una review a un componente diverso dall'autore.

Controlliamo anche l'esito della pipeline nella scheda della PR.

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

## Come usiamo le Issues

Per iniziare usiamo i modelli già presenti in `.github/ISSUE_TEMPLATE/`:

- **Attività**: compiti generici, preparazione e documentazione.
- **Funzionalità**: comportamento nuovo da aggiungere all'applicazione.
- **Bug**: qualcosa che non funziona come dovrebbe.

Ogni Issue dovrebbe avere un titolo semplice, una persona responsabile (assignee) e dei criteri per capire quando il lavoro è finito. Per esempio: "L'app risponde `OK` su `/health` e il test passa".

Se ci fa comodo, in seguito creiamo un progetto Kanban su GitHub Projects con colonne **Da fare → In corso → In review → Fatto**. Non è indispensabile per iniziare.

## Cosa controllo quando faccio una review

- Il risultato corrisponde alla Issue?
- Ho capito il codice senza dover chiedere spiegazioni su ogni riga?
- Ci sono test, oppure è spiegato come è stato verificato?
- Ci sono file inutili, credenziali o modifiche fuori tema?
- La PR modifica solo quello che serve?

Se manca qualcosa, lasciare un commento chiaro e proporre la correzione. La review serve per migliorare il lavoro, non per dare voti tra noi.

## Protezione di Main (da configurare su GitHub)

Quando abbiamo impostato la repository, ci conviene creare una regola per `Main` che richieda Pull Request, almeno **una approvazione** e il superamento dei controlli CI prima del merge (se il piano e i permessi GitHub lo consentono). Queste regole **non sono attivate dal semplice contenuto di questo ZIP**: vanno configurate nelle impostazioni della repository.

## Prima di chiedere il merge

- [ ] Ho collegato la PR alla Issue (`Closes #numero`).
- [ ] Il lavoro è stato verificato localmente.
- [ ] La pipeline passa, se configurata.
- [ ] Ho controllato il diff e non ho inserito file personali.
- [ ] Ho aggiornato i documenti se ho cambiato comportamento o configurazione.
- [ ] Un altro componente ha revisionato la PR.

Quando non sappiamo come fare qualcosa, lo scriviamo nella Issue e ne discutiamo. Meglio chiedere che rischiare di perdere il lavoro.
