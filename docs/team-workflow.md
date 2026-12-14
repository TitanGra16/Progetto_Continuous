# Workflow del team

Il Product Backlog e la pianificazione degli obiettivi settimanali sono su Excel. Per ogni attività operativa creiamo una GitHub Issue e usiamo il [Project Kanban](https://github.com/users/TitanGra16/projects/6/views/1) come fonte dello stato. I passaggi diversi dall'aggiunta, chiusura e riapertura automatizzate si aggiornano manualmente.

Il flusso della board è **Backlog → Ready → In Progress → In Review → Done**. I limiti organizzativi WIP sono 4 in In Progress e 4 in In Review; non sono blocchi tecnici o limiti alle assegnazioni. Le Issue annullate o Not planned sono escluse dal conteggio delle attività completate.

Per sviluppare, creare un branch temporaneo da `Main` per l'attività, lavorare e verificare la modifica, quindi aprire una Pull Request verso `Main`. Non si fanno push diretti su `Main` durante lo sviluppo ordinario. La PR richiede la review di almeno un altro componente e CI verde; usare `Closes #numero` solo quando la PR completa l'intera Issue. Integrare con **Squash and merge**; il branch remoto viene eliminato automaticamente.

Queste regole sono concordate dal gruppo e non imposte dalla branch protection, che non è attiva nella repository privata. Comandi, convenzioni di branch e gestione delle Issues sono in [CONTRIBUTING.md](../CONTRIBUTING.md); il processo e le metriche sono in [processo-sviluppo.md](processo-sviluppo.md).

