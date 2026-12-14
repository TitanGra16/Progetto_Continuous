# Processo di sviluppo

## Metodo e organizzazione

Abbiamo scelto un approccio **Agile** invece di pianificare tutto in modo sequenziale: la traccia del progetto finale non è ancora formalizzata e vogliamo poter rivedere le priorità e il lavoro in base ai risultati. Organizziamo il flusso con **Kanban**, senza ruoli o cerimonie Scrum.

Il Product Backlog è organizzato su Excel per raccogliere user stories con ID, criteri di accettazione, priorità e stime. La traccia e i contenuti del backlog finale non sono ancora formalizzati. Ogni settimana definiamo su Excel gli obiettivi incrementali e scegliamo le user stories da affrontare. Creiamo GitHub Issues per le attività operative; GitHub Projects è la fonte dello stato di ciascuna Issue.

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

Il gruppo è composto da Giuseppe Maglione, Marco Marinanza, Francesco Patricelli e Davide Benignetti. Non sono assegnati ruoli fissi: ci coordiniamo e condividiamo sviluppo, documentazione, test e review.

Ogni settimana definiamo gli obiettivi e selezioniamo le user stories dal backlog Excel. Per renderle operative, apriamo le Issues necessarie, assegniamo le attività e procediamo con sviluppo e verifica continui. A fine settimana controlliamo i risultati e ripianifichiamo le attività incomplete, aggiornando i dati di pianificazione.

## Metriche

Registriamo, senza anticipare risultati non verificati:

- attività pianificate e completate;
- percentuale di completamento delle attività pianificate, escludendo quelle annullate o Not planned;
- attività incomplete o bloccate;
- esiti della CI.

## Integrazione del codice

Usiamo **GitHub Flow**: un branch temporaneo per attività e Pull Request verso `Main`, senza push diretti su `Main` durante lo sviluppo ordinario. Prima del merge serve almeno una review di un altro componente e la CI verde; integriamo con squash merge e cancellazione automatica del branch remoto. Le regole sono concordate dal gruppo, ma la branch protection non è attiva nella repository privata.

I dettagli dei comandi e della collaborazione sono in [CONTRIBUTING.md](../CONTRIBUTING.md) e [docs/team-workflow.md](team-workflow.md).
