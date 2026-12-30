# Processo di sviluppo

## Metodo e organizzazione

Per lo sviluppo di Kart Play abbiamo scelto di seguire un
approccio Agile, organizzando il lavoro tramite Kanban.

Abbiamo preferito questo approccio rispetto a uno sequenziale
perché ci permette di sviluppare e verificare le funzionalità
un po' alla volta, intervenendo su eventuali problemi senza
dover aspettare la fine del progetto.

Abbiamo suddiviso il lavoro in quattro settimane, che nel
progetto chiamiamo sprint. Ogni settimana ha un obiettivo
e un insieme di attività da completare.

Per organizzare il lavoro utilizziamo:

- Excel per il Product Backlog e la pianificazione settimanale.
- GitHub Issues per descrivere e assegnare le attività.
- GitHub Projects per tenere traccia del loro avanzamento.
- Pull Request per controllare e integrare le modifiche.

Le stime delle user story sono state concordate dal gruppo
tramite Planning Poker.

## Board Kanban

Il progetto privato [Progetto Continuous](https://github.com/users/TitanGra16/projects/6/views/1) usa queste colonne:

- **Backlog**: attività da pianificare.
- **Ready**: attività pronte per essere iniziate.
- **In Progress**: attività in sviluppo.
- **In Review**: Pull Request pronta per la revisione.
- **Done**: attività completate.

I limiti WIP organizzativi sono 4 elementi in In Progress e 4 in In Review; non ci sono altri limiti. Sono indicazioni del gruppo, modificabili, non blocchi tecnici né limiti alle assegnazioni. I campi visibili sono Title, Assignees, Labels, Linked pull requests e Priority; Priority ammette High, Medium e Low. Non usiamo un campo Iteration.

L'Auto-add to project aggiunge le Issue aperte di `Progetto_Continuous` che corrispondono al filtro `is:issue is:open` in Backlog. La chiusura sposta l'elemento in Done e la riapertura lo riporta in Backlog. Gli altri passaggi sono manuali. Le Issue annullate o marcate Not planned non contano come completate nelle metriche anche se si trovano in Done.

## Team e pianificazione

Il gruppo MelonMusk è composto da quattro studenti.

Non abbiamo assegnato ruoli fissi, ma abbiamo suddiviso
le attività in base alle disponibilità e alle parti del
progetto su cui ciascuno ha lavorato maggiormente.

| Componente | Attività principali |
| --- | --- |
| Giuseppe Maglione | Backlog, autenticazione, consultazione delle prenotazioni, risultati e documentazione |
| Marco Marinanza | Architettura, sessioni, gestione delle gare e integrazione tra servizi |
| Francesco Patricelli | Frontend, Docker Compose e integrazione delle interfacce |
| Davide Benignetti | Database, migrazioni, pipeline CI, gestione dei tracciati e prenotazioni |

Tutti i componenti contribuiscono anche ai test, alla
documentazione e alla revisione del codice degli altri.

### Organizzazione settimanale

All'inizio di ogni settimana controlliamo il backlog,
definiamo l'obiettivo da raggiungere e ci dividiamo
le attività.

Durante lo sviluppo ci aggiorniamo tramite il gruppo
e le discussioni su GitHub, soprattutto quando dobbiamo
modificare file o funzionalità condivise.

Quando una funzionalità è pronta, apriamo una Pull Request
e chiediamo a un altro componente di revisionarla.

Alla fine della settimana controlliamo cosa è stato
completato, quali problemi abbiamo incontrato e cosa
rimane da fare.

## Metriche

Per capire come procede il progetto utilizziamo i dati
raccolti nel backlog e nelle esecuzioni di GitHub Actions.

Per ogni settimana consideriamo:

- Story Point pianificati e completati.
- Numero di attività pianificate e completate.
- Attività rimaste incomplete, bloccate o annullate.
- Percentuale di completamento.
- Numero di esecuzioni della pipeline ed esiti positivi.

Gli Story Point vengono assegnati alle user story.
I task tecnici vengono conteggiati tra le attività,
ma non ricevono una stima in Story Point.

Le attività annullate vengono escluse dal calcolo
della percentuale di completamento.

I risultati e i problemi riscontrati sono riportati
nel [resoconto degli sprint](resoconto.md).

## Integrazione del codice

Usiamo **GitHub Flow**: un branch temporaneo per attività e Pull Request verso `Main`, senza push diretti su `Main` durante lo sviluppo ordinario. Prima del merge serve almeno una review di un altro componente e la CI verde; integriamo con squash merge e cancellazione automatica del branch remoto. Le regole sono concordate dal gruppo, ma la branch protection non è attiva nella repository privata.

I dettagli dei comandi e della collaborazione sono in [CONTRIBUTING.md](../CONTRIBUTING.md) e [docs/team-workflow.md](team-workflow.md).
