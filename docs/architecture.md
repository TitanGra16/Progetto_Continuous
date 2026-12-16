# Architettura

## Obiettivo e stato delle decisioni

Kart Play è progettato come applicazione web suddivisa in tre microservizi,
coerenti con le aree funzionali del progetto. La suddivisione qui descritta è
la base concordata finora per la Issue #8; le scelte ancora da confrontare
sono indicate esplicitamente come aperte.

Il repository contiene attualmente una demo Java e non implementa ancora
questa architettura. Il documento descrive il sistema previsto, non lo stato
del codice esistente.

## Componenti e responsabilità

| Componente | Responsabilità | Dati di cui è proprietario |
| --- | --- | --- |
| Frontend web | Interfaccia per visitatori, clienti e gestore; mostra le funzionalità consentite e invia richieste ai servizi. | Nessun dato di dominio persistente. |
| User Service | Registrazione, autenticazione, profili e assegnazione/gestione dei ruoli. La registrazione pubblica assegna il ruolo cliente; l'account gestore è predisposto. | Utenti, credenziali protette e ruoli. |
| Booking Service | Gestione dei tracciati, sessioni, prenotazioni e disponibilità. È l'autorità sull'agenda condivisa dei tracciati, inclusi gli slot riservati alle gare. | Tracciati, sessioni, prenotazioni e calendario degli utilizzi. |
| Race Service | Creazione e gestione delle gare, iscrizioni, inserimento e pubblicazione dei risultati, classifiche e storico. | Gare, iscrizioni e risultati. |

Ogni servizio è responsabile delle regole di dominio e delle scritture sui
propri dati. Gli altri componenti accedono a tali dati tramite le API del
servizio proprietario, non tramite query dirette sul suo database.

## Diagramma

```mermaid
flowchart LR
    Browser[Frontend web]
    User[User Service]
    Booking[Booking Service]
    Race[Race Service]
    UserDB[(Dati utenti)]
    BookingDB[(Dati tracciati e prenotazioni)]
    RaceDB[(Dati gare e risultati)]

    Browser -->|REST/JSON| User
    Browser -->|REST/JSON| Booking
    Browser -->|REST/JSON| Race
    Race -->|REST: riserva o libera uno slot| Booking
    Race -->|REST: dati pubblici per i risultati| User
    User --> UserDB
    Booking --> BookingDB
    Race --> RaceDB
```

Il frontend chiama direttamente le API REST dei tre servizi su HTTP con
payload JSON. Questa è la configurazione iniziale più semplice perché non
richiede un gateway aggiuntivo; frontend e servizi dovranno però essere
configurati per consentire le richieste cross-origin (CORS). Le richieste tra
microservizi usano REST sincrono: Race Service chiede a Booking Service di
riservare gli slot e a User Service i soli dati pubblici (nome e cognome)
necessari ai risultati. Questa scelta evita di introdurre un message broker,
ma rende ogni chiamata dipendente dalla disponibilità del servizio chiamato e
richiede timeout ed errori espliciti. Un reverse proxy/API gateway potrà
essere introdotto in seguito se sarà necessario esporre un unico endpoint
pubblico.

## Agenda condivisa e coordinamento

Sessioni e gare usano gli stessi tracciati: una verifica locale nel solo
Booking Service o nel solo Race Service non sarebbe sufficiente a impedire
sovrapposizioni. Perciò il Booking Service mantiene l'agenda autorevole e
accetta slot sia per le sessioni sia per le gare.

Quando il gestore crea o modifica una gara, il Race Service chiede al Booking
Service di riservare l'intervallo sul tracciato. La prenotazione dello slot
viene accettata soltanto se il tracciato è attivo e l'intervallo non si
sovrappone ad altri utilizzi. Il Race Service registra la gara dopo la
risposta positiva; se la registrazione fallisce dopo la riserva, deve chiedere
al Booking Service di liberare lo slot. L'eventuale rimozione di una gara
libera la relativa riserva.

Questa operazione coinvolge due servizi e non può essere coperta da una
transazione SQL unica. Il flusso deve quindi gestire esplicitamente esiti
parziali, timeout e tentativi ripetuti; il dettaglio del meccanismo di
compensazione e idempotenza resta da definire nell'analisi dei contratti API.
La stessa autorità centralizzata permette al Booking Service di rifiutare la
disattivazione di un tracciato con sessioni o gare future.

Le capienze di sessioni e gare vengono invece applicate dal rispettivo
servizio proprietario all'interno di un'operazione atomica: Booking Service
per le prenotazioni e Race Service per le iscrizioni. In questo modo le
richieste concorrenti non possono confermare posti oltre il limite.

## Separazione dei dati

Ogni microservizio mantiene i propri dati e non usa chiavi esterne verso il
database di un altro servizio. Per esempio, prenotazioni, gare e iscrizioni
conservano gli identificativi dell'utente o del tracciato necessari a
collegare le informazioni, ma la relativa anagrafica rimane di proprietà del
servizio responsabile.

L'eventuale uso di un'unica istanza MySQL con tre database separati è una
possibile configurazione di distribuzione, non una condivisione dei dati:
ogni servizio deve usare solo il proprio database. La scelta finale di
istanza, schemi, tabelle, chiavi e vincoli sarà descritta nel documento
[Dati e contratti REST](api.md).

## Motivazioni e alternative

La suddivisione in User, Booking e Race segue le aree funzionali del backlog e
assegna a ciascun servizio la responsabilità delle proprie regole e dei propri
dati. Separare gli utenti, le attività prenotabili e le competizioni rende
espliciti i confini di responsabilità e permette di sviluppare e testare tali
aree in modo indipendente.

La separazione comporta anche costi: più processi da avviare, API da
versionare, configurazione e logging distribuiti e coordinamento tra servizi.
In particolare, la riserva di uno slot gara richiede una compensazione se il
salvataggio successivo non riesce. Questi costi vanno mantenuti contenuti
evitando ulteriori servizi senza una responsabilità autonoma.

| Alternativa | Vantaggi | Svantaggi rispetto alla scelta proposta |
| --- | --- | --- |
| Monolite modulare | Avvio e distribuzione più semplici; transazioni locali più immediate per agenda, prenotazioni e gare. | Confini tra responsabilità meno isolati e rilasci non indipendenti. |
| Un servizio distinto per ogni area, incluso un servizio Track/Scheduling | L'agenda condivisa avrebbe un proprietario dedicato e i tre domini applicativi sarebbero più separati. | Aggiunge un quarto servizio e una ulteriore API da mantenere per un progetto di dimensioni contenute. |
| Tre servizi con database condiviso e accesso diretto alle tabelle | Meno chiamate tra servizi e join più semplici. | Accoppia i servizi allo schema altrui, rende difficile rispettare la proprietà dei dati e può aggirare i vincoli di dominio. |
| Comunicazione asincrona tramite eventi e broker | Riduce la dipendenza dalla disponibilità immediata del servizio chiamato e facilita la gestione di eventi. | Introduce broker, consistenza eventuale e maggiore complessità operativa, non necessaria per l'ambito iniziale. |

## Struttura Maven

La proposta è un progetto Maven multi-modulo con un POM aggregatore alla
radice e un modulo applicativo per ciascun microservizio. Il frontend può
essere mantenuto separato dai moduli Java. Il repository usa al momento un
singolo modulo Maven dimostrativo: la migrazione e i framework dei servizi
sono da definire prima dell'implementazione. Si propone inoltre di non
introdurre un modulo condiviso per entità di dominio, per evitare che i
servizi dipendano dai modelli interni gli uni degli altri.

## Decisioni ancora aperte

- Gestione e validazione delle credenziali di autenticazione tra i servizi.
- Meccanismo concreto di compensazione e idempotenza per la riserva degli slot
  delle gare.
- Struttura definitiva dei moduli Maven e framework applicativo.
- Modalità di distribuzione dei database MySQL per ambiente locale e CI.
