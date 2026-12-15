# Kart Play - Descrizione del progetto e requisiti

**Corso:** Continuous Integration and Development  
**Anno accademico:** 2026/2027  
**Gruppo:** MelonMusk

## 1. Presentazione del progetto

### 1.1 Traccia originale

La proposta scelta dal gruppo è Kart Play, presentata dal docente:

> Una piattaforma di prenotazione per un centro di go kart, con la possibilità di registrarsi, di scegliere i tracciati avendo una pagina con delle informazioni per ognuno di essi, di richiedere l'iscrizione ad una gara; la piattaforma include pure uno storico per mostrare i tempi di vecchi partecipanti per ogni tracciato, tutto supervisionato e gestito dal proprietario.

### 1.2 Descrizione

Kart Play è una piattaforma web pensata per gestire le attività di un centro di go-kart.

Attraverso la piattaforma, gli utenti potranno consultare i tracciati, registrarsi, prenotare sessioni, iscriversi alle gare e consultare i risultati delle competizioni precedenti.

Il gestore del centro avrà a disposizione delle funzionalità dedicate per amministrare i tracciati, organizzare le sessioni e le gare, controllare le prenotazioni e pubblicare i risultati.

## 2. Obiettivi del progetto

L'obiettivo principale è semplificare la gestione delle attività del centro di go-kart, offrendo ai clienti un unico punto di accesso ai servizi disponibili.

Gli obiettivi del progetto sono:

- Facilitare la consultazione delle informazioni sui tracciati.
- Consentire ai clienti di prenotare le sessioni.
- Semplificare l'iscrizione alle gare.
- Evitare prenotazioni e iscrizioni oltre la capienza disponibile.
- Evitare sovrapposizioni tra sessioni e gare sullo stesso tracciato.
- Consentire al gestore di controllare e organizzare le attività del centro.
- Conservare e rendere consultabili i risultati delle gare precedenti.

## 3. Attori del sistema

Sono state individuate tre tipologie di utenti.

### 3.1 Visitatore

È un utente che non ha ancora effettuato l'accesso alla piattaforma.

Può:

- Consultare il catalogo dei tracciati.
- Visualizzare le informazioni di un singolo tracciato.
- Registrarsi alla piattaforma.
- Accedere con un account già esistente.

### 3.2 Cliente

È un utente registrato che ha effettuato l'accesso.

Oltre a consultare i tracciati, può:

- Visualizzare le sessioni disponibili.
- Prenotare e annullare una sessione.
- Consultare le proprie prenotazioni.
- Visualizzare le gare disponibili.
- Iscriversi a una gara e annullare la propria iscrizione.
- Consultare le proprie iscrizioni.
- Visualizzare le classifiche e lo storico dei tempi pubblicati.
- Disconnettersi dalla piattaforma.

### 3.3 Gestore

È l'utente responsabile dell'amministrazione del centro di go-kart.

Può:

- Creare, modificare e disattivare i tracciati.
- Configurare le sessioni e le relative disponibilità.
- Monitorare le prenotazioni.
- Organizzare le gare.
- Consultare l'elenco dei partecipanti alle gare.
- Registrare i tempi dei partecipanti.
- Pubblicare i risultati delle competizioni.

L'account del gestore viene predisposto dal sistema e non può essere ottenuto attraverso la normale registrazione di un cliente.

## 4. Requisiti funzionali

I requisiti funzionali descrivono le operazioni che il sistema deve permettere agli utenti di svolgere.

Sono stati suddivisi in cinque aree, corrispondenti ai temi individuati nel Product Backlog.

### 4.1 Gestione utenti

| ID | Requisito | User Story |
| --- | --- | --- |
| RF-01 | Il sistema deve permettere ai visitatori di registrarsi inserendo nome, cognome, email e password. | UE-04 |
| RF-02 | Il sistema deve permettere agli utenti registrati di effettuare l'accesso e disconnettersi. | UE-05 |

### 4.2 Gestione dei tracciati

| ID | Requisito | User Story |
| --- | --- | --- |
| RF-03 | Il sistema deve mostrare il catalogo dei tracciati attivi anche agli utenti non autenticati. | UE-01 |
| RF-04 | Il sistema deve mostrare nome, descrizione, lunghezza e capienza massima di ogni tracciato attivo. | UE-02 |
| RF-05 | Il gestore deve poter creare, modificare e disattivare i tracciati. | UE-03 |

### 4.3 Gestione delle prenotazioni

| ID | Requisito | User Story |
| --- | --- | --- |
| RF-06 | Il gestore deve poter configurare le sessioni indicando tracciato, orario, durata e capienza. | UE-06 |
| RF-07 | Il cliente deve poter consultare le sessioni e i posti disponibili. | UE-07 |
| RF-08 | Il cliente deve poter prenotare un posto in una sessione disponibile. | UE-08 |
| RF-09 | Il cliente deve poter consultare le proprie prenotazioni. | UE-09 |
| RF-10 | Il cliente deve poter annullare una propria prenotazione prima dell'inizio della sessione. | UE-10 |
| RF-11 | Il gestore deve poter consultare le prenotazioni e controllare i posti occupati e quelli disponibili. | UE-11 |

### 4.4 Gestione delle competizioni

| ID | Requisito | User Story |
| --- | --- | --- |
| RF-12 | Il gestore deve poter organizzare una gara indicando nome, tracciato, data, orario, durata e capienza. | UE-12 |
| RF-13 | Il cliente deve poter consultare le gare disponibili. | UE-13 |
| RF-14 | Il cliente deve poter iscriversi a una gara, ricevendo conferma automatica se sono disponibili posti e vengono rispettate le condizioni previste. | UE-14 |
| RF-15 | Il gestore deve poter consultare l'elenco dei partecipanti confermati a una gara. | UE-15 |
| RF-16 | Il cliente deve poter annullare la propria iscrizione prima dell'inizio della gara. | UE-16 |
| RF-17 | Il cliente deve poter consultare le proprie iscrizioni alle gare. | UE-17 |

### 4.5 Gestione dei risultati

| ID | Requisito | User Story |
| --- | --- | --- |
| RF-18 | Il gestore deve poter registrare manualmente il miglior tempo sul giro dei partecipanti a una gara conclusa. | UE-18 |
| RF-19 | Il gestore deve poter pubblicare i risultati delle gare. | UE-19 |
| RF-20 | Il cliente deve poter consultare la classifica di una gara con risultati pubblicati. | UE-20 |
| RF-21 | Il cliente deve poter consultare lo storico dei tempi pubblicati per ogni tracciato. | UE-21 |

## 5. Requisiti non funzionali

I requisiti non funzionali descrivono le caratteristiche che il sistema deve rispettare, indipendentemente dalle singole funzionalità.

### 5.1 Sicurezza

- RNF-01: Le password degli utenti non devono essere salvate in chiaro, ma mediante un algoritmo di hashing adatto alla memorizzazione delle password.
- RNF-02: L'accesso alle funzionalità protette deve essere verificato dal backend in base all'autenticazione e al ruolo dell'utente.
- RNF-03: Le credenziali del database e gli altri dati riservati di configurazione non devono essere pubblicati nella repository.
- RNF-04: Ogni cliente deve poter accedere soltanto alle proprie prenotazioni e iscrizioni.
- RNF-05: Le classifiche e lo storico dei tempi non devono esporre email o altri dati riservati dei partecipanti.

### 5.2 Affidabilità e integrità dei dati

- RNF-06: Il sistema deve mantenere i dati salvati anche dopo il riavvio ordinario dell'applicazione.
- RNF-07: Il sistema deve garantire il rispetto della capienza delle sessioni e delle gare anche in presenza di richieste contemporanee.
- RNF-08: I dati ricevuti dal sistema devono essere validati prima di essere salvati.
- RNF-09: La disattivazione di un tracciato non deve comportare la perdita dei dati storici associati.

### 5.3 Usabilità

- RNF-10: L'interfaccia deve consentire agli utenti di individuare facilmente le funzionalità disponibili per il proprio ruolo.
- RNF-11: In caso di operazioni non valide, il sistema deve mostrare messaggi di errore comprensibili.
- RNF-12: L'interfaccia deve essere utilizzabile attraverso un browser web.

### 5.4 Manutenibilità e testabilità

- RNF-13: Il codice deve essere organizzato separando le responsabilità dei diversi componenti dell'applicazione.
- RNF-14: Le principali regole del dominio devono poter essere verificate attraverso test automatici.
- RNF-15: Le modifiche al codice devono essere sottoposte ai controlli automatici previsti dalla pipeline di integrazione continua.
- RNF-16: La documentazione deve essere mantenuta coerente con le funzionalità e le configurazioni effettivamente implementate.

### 5.5 Portabilità e riproducibilità

- RNF-17: L'applicazione deve poter essere avviata attraverso Docker Compose, seguendo le istruzioni presenti nella documentazione.
- RNF-18: L'ambiente di sviluppo deve poter essere riprodotto sui computer dei componenti del gruppo.
- RNF-19: Le configurazioni necessarie alla compilazione, ai test e all'avvio dell'applicazione devono essere versionate nella repository.