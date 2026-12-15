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