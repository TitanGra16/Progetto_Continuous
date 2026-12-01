# Scelte tecnologiche (iniziali)

Queste sono le tecnologie che abbiamo deciso di provare nella base. Le confermeremo quando arriverà la traccia.

| Cosa ci serve | Per ora scegliamo | Alternativa / perché |
| --- | --- | --- |
| Linguaggio dell'esempio | Java 21 | Il corso cita Maven/Gradle; Java è comodo per provare build e JUnit. |
| Build | Maven | Gradle andrebbe bene, ma partire con Maven ci sembra più semplice. |
| Test | JUnit 5 | Integrato nel progetto Maven. |
| Pipeline | GitHub Actions | È dentro GitHub; Jenkins sarebbe possibile ma richiede una configurazione separata. |
| Container | Docker | Per provare avvio e versione dell'immagine. |
| Più container | Docker Compose | Il professore lo permette come alternativa a Kubernetes nei progetti semplici. |
| Gestione codice | GitHub Flow | Un branch per attività, PR, squash merge. |
| Organizzazione | Issues + Kanban leggero | Facile da capire in quattro. |

## XaaS / cloud

Dovremo indicare i servizi effettivamente usati nel progetto finale:

- **SaaS:** GitHub come servizio online per codice, PR e automazioni.
- **IaaS / PaaS:** da scegliere **solo se servirà** un hosting o ambiente cloud vero.
- **Risorse dinamiche:** per adesso eseguiamo l'esempio in container Docker in locale.

Non affermiamo di aver fatto un deploy su AWS/Azure: al momento non l'abbiamo fatto, e la consegna del professore permette di motivare le scelte.

## Alternative da citare nella relazione

- Jenkins rispetto a GitHub Actions.
- Gradle rispetto a Maven.
- Kubernetes rispetto a Docker Compose.
- Architettura monolitica/modulare rispetto a microservizi.

Sono confronti da completare usando l'esperienza fatta sul progetto finale.
