# Scelte tecnologiche

Queste sono le tecnologie e gli strumenti usati per la base del progetto. La traccia e il backlog del progetto finale non sono ancora formalizzati; le scelte applicative potranno essere riviste quando saranno definiti.

| Cosa ci serve | Per ora scegliamo | Alternativa / perché |
| --- | --- | --- |
| Linguaggio dell'esempio | Java 21 | Il corso cita Maven/Gradle; Java è comodo per provare build e JUnit. |
| Build | Maven | Gradle andrebbe bene, ma partire con Maven ci sembra più semplice. |
| Test | JUnit 5 | Integrato nel progetto Maven. |
| Pipeline | GitHub Actions | È dentro GitHub; Jenkins sarebbe possibile ma richiede una configurazione separata. |
| Container | Docker | Per provare avvio e versione dell'immagine. |
| Più container | Docker Compose | Il professore lo permette come alternativa a Kubernetes nei progetti semplici. |
| Gestione codice | GitHub Flow | Branch temporaneo per attività, PR verso `Main`, review e squash merge. |
| Product Backlog | Excel | User stories con ID, criteri di accettazione, priorità e stime; pianificazione settimanale sullo stesso strumento. |
| Attività e stato | GitHub Issues + GitHub Projects | Issues per le attività operative; il Project è la fonte dello stato Kanban. |

## XaaS / cloud

Servizi e ambienti effettivamente usati:

- **SaaS:** GitHub per repository, Issues, Pull Requests, Project e automazioni.
- **IaaS / PaaS:** da scegliere **solo se servirà** un hosting o ambiente cloud vero.
- **Risorse dinamiche:** per adesso eseguiamo l'esempio in container Docker in locale.

Non affermiamo di aver fatto un deploy su AWS/Azure: al momento non l'abbiamo fatto, e la consegna del professore permette di motivare le scelte.

## Alternative da citare nella relazione

- Jenkins rispetto a GitHub Actions.
- Gradle rispetto a Maven.
- Kubernetes rispetto a Docker Compose.
- Architettura monolitica/modulare rispetto a microservizi.

Sono confronti da completare usando l'esperienza fatta sul progetto finale.
