# Architettura

## Obiettivo e stato delle decisioni

Kart Play è progettato come applicazione web suddivisa in tre microservizi,
coerenti con le aree funzionali del progetto. La suddivisione qui descritta è
la base concordata finora per la Issue #8.

## Componenti e responsabilità

| Componente | Responsabilità | Dati di cui è proprietario |
| --- | --- | --- |
| Frontend web | Interfaccia per visitatori, clienti e gestore; mostra le funzionalità consentite e invia richieste ai servizi. | Nessun dato di dominio persistente. |
| User Service | Registrazione, autenticazione, profili e assegnazione/gestione dei ruoli. La registrazione pubblica assegna il ruolo cliente; l'account gestore è predisposto. | Utenti, credenziali protette, sessioni autenticate e ruoli. |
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
    Booking -->|REST: verifica sessione| User
    Race -->|REST: verifica sessione| User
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
necessari ai risultati; Booking e Race verificano inoltre le credenziali
opache presso User Service per ogni richiesta protetta. Logout revoca la
sessione conservata da User Service. Le chiamate interne usano HTTPS e una
credenziale tecnica distinta per ciascun servizio, inviata
nell'intestazione `X-Credenziale-Servizio`; le credenziali sono configurate
fuori dal codice e le API interne non sono esposte ai client.Un reverse proxy/API 
gateway potrà essere introdotto in seguito se sarà necessario esporre un unico endpoint pubblico.

## Agenda condivisa e coordinamento

Sessioni e gare usano gli stessi tracciati: una verifica locale nel solo
Booking Service o nel solo Race Service non sarebbe sufficiente a impedire
sovrapposizioni. Perciò il Booking Service mantiene l'agenda autorevole e
accetta slot sia per le sessioni sia per le gare.

Quando il gestore crea una gara, il Race Service salva prima la richiesta in
stato tecnico `IN_ATTESA`, con una chiave di prenotazione stabile, e poi chiede
al Booking Service di riservare l'intervallo. Booking verifica che il
tracciato sia attivo, che la capienza richiesta sia valida e che non ci siano
sovrapposizioni. Dopo la conferma, Race salva l'identificativo
dell'occupazione e porta la gara a `PROGRAMMATA`. Un conflitto definitivo
porta la richiesta a `RIFIUTATA`; le gare non programmate non sono visibili ai
clienti.

I due servizi non possono usare una transazione SQL unica. In caso di timeout
o indisponibilità, la gara resta `IN_ATTESA` e Race ripete la richiesta con la
stessa chiave idempotente; Booking restituisce l'occupazione esistente se
l'aveva già creata. Un processo di recupero riprende le richieste in attesa
anche dopo il riavvio del Race Service. Questa saga evita di perdere la
richiesta e limita le occupazioni orfane senza introdurre un message broker.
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

La configurazione scelta è un'unica istanza MySQL con tre database separati:
`user_db`, `booking_db` e `race_db`. Questo semplifica l'avvio locale
e la CI senza condividere gli schemi: ogni servizio usa soltanto il proprio
database e i propri dati. Le tabelle, le chiavi e i vincoli sono descritti nel
documento [Dati e contratti REST](api.md).

## Motivazioni

La suddivisione in User, Booking e Race segue le aree funzionali del backlog e
assegna a ciascun servizio la responsabilità delle proprie regole e dei propri
dati. Separare gli utenti, le attività prenotabili e le competizioni rende
espliciti i confini di responsabilità e permette di sviluppare e testare tali
aree in modo indipendente.

La separazione comporta anche costi: più processi da avviare, API da
versionare, configurazione e logging distribuiti e coordinamento tra servizi.
La programmazione delle gare richiede inoltre una saga persistente con
ritentativi idempotenti in caso di esiti temporaneamente incerti. Questi costi
vanno mantenuti contenuti evitando ulteriori servizi senza una responsabilità
autonoma.

## Struttura Maven

La repository sarà un progetto Maven multi-modulo con un POM aggregatore alla
radice (`packaging` `pom`) e tre moduli applicativi indipendenti:
`user-service`, `booking-service` e `race-service`. Ogni modulo sarà
un'applicazione Spring Boot eseguibile, con configurazione, dipendenze e test
propri; il frontend resterà separato dai moduli Java. Le versioni delle
dipendenze Spring saranno gestite centralmente dal progetto radice. Non ci
sarà un modulo condiviso per entità di dominio, per evitare che i servizi
dipendano dai modelli interni gli uni degli altri.
