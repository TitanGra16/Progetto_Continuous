# Kart Play - Descrizione del progetto e requisiti

**Corso:** Continuous Integration and Development  
**Anno accademico:** 2026/2027  
**Gruppo:** MelonMusk

## Indice

- [1. Presentazione del progetto](#1-presentazione-del-progetto)
  - [1.1 Traccia originale](#11-traccia-originale)
  - [1.2 Descrizione](#12-descrizione)
- [2. Obiettivi del progetto](#2-obiettivi-del-progetto)
- [3. Attori del sistema](#3-attori-del-sistema)
  - [3.1 Visitatore](#31-visitatore)
  - [3.2 Cliente](#32-cliente)
  - [3.3 Gestore](#33-gestore)
- [4. Requisiti funzionali](#4-requisiti-funzionali)
  - [4.1 Gestione utenti](#41-gestione-utenti)
  - [4.2 Gestione dei tracciati](#42-gestione-dei-tracciati)
  - [4.3 Gestione delle prenotazioni](#43-gestione-delle-prenotazioni)
  - [4.4 Gestione delle competizioni](#44-gestione-delle-competizioni)
  - [4.5 Gestione dei risultati](#45-gestione-dei-risultati)
- [5. Requisiti non funzionali](#5-requisiti-non-funzionali)
  - [5.1 Sicurezza](#51-sicurezza)
  - [5.2 Affidabilità e integrità dei dati](#52-affidabilità-e-integrità-dei-dati)
  - [5.3 Usabilità](#53-usabilità)
  - [5.4 Manutenibilità e testabilità](#54-manutenibilità-e-testabilità)
  - [5.5 Portabilità e riproducibilità](#55-portabilità-e-riproducibilità)
- [6. Regole del dominio](#6-regole-del-dominio)
  - [6.1 Utenti e autenticazione](#61-utenti-e-autenticazione)
  - [6.2 Tracciati](#62-tracciati)
  - [6.3 Sessioni e prenotazioni](#63-sessioni-e-prenotazioni)
  - [6.4 Gare e iscrizioni](#64-gare-e-iscrizioni)
  - [6.5 Disponibilità dei tracciati](#65-disponibilità-dei-tracciati)
  - [6.6 Risultati, classifiche e storico](#66-risultati-classifiche-e-storico)
- [7. Vincoli e funzionalità escluse](#7-vincoli-e-funzionalità-escluse)
- [8. Riferimenti e documentazione](#8-riferimenti-e-documentazione)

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

## 6. Regole del dominio

Le regole del dominio definiscono i vincoli che devono essere rispettati durante il funzionamento dell'applicazione. Queste regole rappresentano un riferimento comune per lo sviluppo delle funzionalità e dei relativi test.

### 6.1 Utenti e autenticazione

- Ogni utente registrato deve essere identificato da un account personale.
- Non possono esistere due account con lo stesso indirizzo email.
- La registrazione richiede nome, cognome, email e password.
- A ogni nuovo account registrato viene assegnato automaticamente il ruolo di cliente.
- Un cliente non può assegnarsi autonomamente il ruolo di gestore.
- L'account del gestore viene predisposto durante la configurazione del sistema.
- La consultazione dei tracciati non richiede l'autenticazione.
- Per effettuare prenotazioni o iscriversi alle gare è necessario essere autenticati.
- Le operazioni amministrative sono riservate al gestore.

### 6.2 Tracciati

- Il sistema gestisce un unico centro di go-kart, che può disporre di più tracciati.
- Ogni tracciato possiede un nome, una descrizione, una lunghezza e una capienza massima.
- Il nome è obbligatorio, mentre lunghezza e capienza devono essere maggiori di zero.
- Soltanto il gestore può creare, modificare e disattivare un tracciato.
- Nel catalogo vengono mostrati soltanto i tracciati attivi.
- Un tracciato disattivato non può essere utilizzato per nuove prenotazioni o iscrizioni.
- La disattivazione non deve eliminare le informazioni storiche associate al tracciato.
- Il gestore non può disattivare un tracciato se sono presenti sessioni o gare future associate a esso.
- In questo caso il sistema rifiuta la disattivazione e mostra un messaggio di errore.

### 6.3 Sessioni e prenotazioni

Una sessione rappresenta un intervallo di tempo durante il quale i clienti possono utilizzare un determinato tracciato.

- Le sessioni vengono configurate dal gestore su tracciati attivi.
- Ogni sessione possiede una data, un orario di inizio, una durata e una capienza.
- La durata deve essere positiva, la capienza deve essere maggiore di zero e non può superare quella del tracciato.
- Non è possibile creare una sessione con un orario di inizio già trascorso.
- Due sessioni sullo stesso tracciato non possono sovrapporsi.
- Una sessione non può sovrapporsi a una gara sullo stesso tracciato.
- Ogni cliente può prenotare un solo posto per ciascuna sessione.
- Non sono consentite prenotazioni attive duplicate per lo stesso cliente e la stessa sessione.
- Un cliente non può prenotare sessioni con orari sovrapposti, anche su tracciati diversi.
- La prenotazione viene confermata automaticamente se la sessione non è ancora iniziata e sono disponibili posti.
- Non è possibile superare la capienza della sessione, anche in presenza di richieste contemporanee.
- Il cliente può annullare una propria prenotazione soltanto prima dell'inizio della sessione.
- L'annullamento libera un posto. Ripetere l'operazione non deve liberare ulteriori posti.
- Un cliente che ha annullato una prenotazione può prenotare nuovamente la stessa sessione, purché questa non sia ancora iniziata e siano disponibili posti.

Una prenotazione può assumere i seguenti stati:

| Stato | Descrizione |
| --- | --- |
| Confermata | Il cliente ha un posto riservato nella sessione. |
| Annullata | Il cliente ha rinunciato alla prenotazione e il posto è stato liberato. |

### 6.4 Gare e iscrizioni

Una gara rappresenta una competizione organizzata dal gestore su uno dei tracciati del centro.

- Ogni gara possiede un nome, un tracciato, una data, un orario, una durata e un numero massimo di partecipanti.
- Il tracciato utilizzato deve essere attivo al momento della creazione della gara.
- La durata deve essere positiva, il numero massimo di partecipanti deve essere maggiore di zero e non può superare la capienza del tracciato.
- Non è possibile organizzare una gara con un orario di inizio già trascorso.
- Due gare sullo stesso tracciato non possono sovrapporsi.
- Una gara non può sovrapporsi a una sessione sullo stesso tracciato.
- Soltanto i clienti autenticati possono iscriversi.
- Non sono consentite iscrizioni attive duplicate per lo stesso cliente e la stessa gara.
- L'iscrizione viene confermata automaticamente se la gara non è ancora iniziata, il tracciato è attivo e sono disponibili posti.
- Non è prevista un'approvazione manuale delle iscrizioni da parte del gestore.
- Il numero di iscrizioni confermate non può superare il numero massimo di partecipanti, anche in presenza di richieste contemporanee.
- Il cliente può annullare la propria iscrizione soltanto prima dell'inizio della gara.
- L'annullamento libera un posto senza permettere che venga liberato più volte.
- Il gestore può consultare l'elenco dei partecipanti confermati e il numero di posti disponibili.
- Un cliente che ha annullato un'iscrizione può iscriversi nuovamente alla stessa gara, purché questa non sia ancora iniziata e siano disponibili posti.

Un'iscrizione può assumere i seguenti stati:

| Stato | Descrizione |
| --- | --- |
| Confermata | Il cliente risulta iscritto alla gara. |
| Annullata | Il cliente ha rinunciato alla partecipazione. |

La traccia prevede la possibilità di richiedere l'iscrizione a una gara. Il gruppo ha scelto di gestire automaticamente queste richieste, verificando la disponibilità e il rispetto delle condizioni previste.

### 6.5 Disponibilità dei tracciati

Le sessioni e le gare utilizzano gli stessi tracciati del centro. Per questo motivo è necessario gestire in maniera coordinata gli intervalli di utilizzo.

- Uno stesso tracciato non può ospitare contemporaneamente due sessioni, due gare oppure una sessione e una gara.
- Tracciati differenti possono essere utilizzati contemporaneamente.
- La disponibilità dei posti dipende dalla capienza prevista e dal numero di prenotazioni o iscrizioni confermate.
- Le prenotazioni e le iscrizioni annullate non occupano posti.
- Una sessione o una gara già iniziata non può ricevere nuove prenotazioni o iscrizioni.

### 6.6 Risultati, classifiche e storico

- I tempi dei partecipanti vengono inseriti manualmente dal gestore.
- È possibile registrare i risultati soltanto dopo la conclusione della gara.
- Possono essere registrati risultati soltanto per partecipanti con un'iscrizione confermata.
- Per ciascun partecipante viene registrato il miglior tempo sul giro.
- I tempi vengono rappresentati mediante valori interi positivi in millisecondi.
- Non possono esistere due risultati per la stessa iscrizione.
- I risultati diventano consultabili dai clienti soltanto dopo la pubblicazione da parte del gestore.
- Non è possibile pubblicare i risultati di una gara non conclusa o priva di risultati validi.
- La classifica viene ordinata in ordine crescente rispetto ai tempi registrati.
- In caso di parità, i partecipanti occupano la stessa posizione.
- Lo storico di un tracciato comprende soltanto i risultati pubblicati delle gare associate a quel tracciato.
- Lo storico non deve esporre indirizzi email o altri dati riservati dei partecipanti.
- Nelle classifiche e nello storico dei tempi i partecipanti vengono identificati attraverso il proprio nome e cognome.

Esempio di classifica con due partecipanti a pari merito:

| Posizione | Partecipante | Miglior tempo (ms) |
| --- | --- | --- |
| 1 | Pilota A | 42500 |
| 2 | Pilota B | 43100 |
| 2 | Pilota C | 43100 |
| 4 | Pilota D | 44800 |

## 7. Vincoli e funzionalità escluse

Per mantenere il progetto compatibile con il tempo a disposizione e con gli obiettivi del corso, il gruppo ha definito alcuni limiti.

Non rientrano nell'attuale ambito del progetto:

- Pagamenti online.
- Gestione di più centri di go-kart.
- Applicazioni native per dispositivi mobili.
- Rilevamento automatico dei tempi tramite dispositivi hardware.
- Invio automatico di notifiche tramite email o SMS.
- Approvazione manuale delle richieste di iscrizione alle gare.
- Registrazione pubblica di account con ruolo gestore.

Queste funzionalità potranno essere valutate come possibili estensioni future, ma non fanno parte del Product Backlog attuale.

## 8. Riferimenti e documentazione

Il Product Backlog condiviso dal gruppo contiene le user stories, i criteri di accettazione, le priorità e le stime delle funzionalità.

GitHub Issues viene utilizzato per gestire le singole attività, mentre il Project Kanban permette di monitorarne lo stato di avanzamento.

Documentazione collegata:

- [Architettura del sistema](architecture.md)
- [Scelte tecnologiche](scelte-tecnologiche.md)
- [Processo di sviluppo](processo-sviluppo.md)
- [Workflow del team](team-workflow.md)
- [Integrazione e distribuzione continua](ci-cd.md)
- [DevSecOps](devsecops.md)
- [Criteri di valutazione](criteri-valutazione.md)

Il presente documento rappresenta il riferimento iniziale per i requisiti del progetto e potrà essere aggiornato durante lo sviluppo, in accordo con le decisioni del gruppo.