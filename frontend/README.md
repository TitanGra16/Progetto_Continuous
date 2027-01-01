# Frontend di Kart Play

Struttura comune dell'interfaccia web (Issue #11). Usa soltanto HTML, CSS e
JavaScript (moduli ES), senza framework, librerie esterne o passaggi di build.
Le pagine delle singole funzionalità vengono aggiunte con le relative user stories.

Come descritto in [docs/architecture.md](../docs/architecture.md), il frontend è
raggiungibile da `http://localhost:8080` e chiama **direttamente** le API REST
dei tre microservizi, senza API Gateway né reverse proxy.

## Struttura

```text
frontend/
  index.html          Home: presentazione, menu e accessi rapidi per ruolo
  tracciati.html      Catalogo pubblico dei tracciati attivi
  tracciato.html      Dettaglio pubblico di un tracciato
  gare.html           Gare future e posti disponibili (cliente e gestore)
  partecipanti.html   Iscritti confermati, posti e tempi per gara (solo gestore)
  sessioni.html       Elenco e disponibilità delle sessioni future (utenti autenticati)
  gestione-tracciati.html  Gestione dei tracciati attivi (solo gestore)
  css/style.css       Stile comune (colori, layout, menu, messaggi, pulsanti, moduli, tabelle)
  css/tracciati.css   Stile del catalogo dei tracciati
  css/gare.css        Disposizione delle schede delle gare
  css/sessioni.css    Stile della pagina delle sessioni future
  css/gestione-tracciati.css  Stile della pagina del gestore
  js/config.js        UNICO punto con gli indirizzi delle API dei microservizi
  js/api.js           Funzione comune `richiesta` per chiamare le API
  js/sessione.js      Interfaccia comune della sessione (ruolo e credenziale)
  js/navigazione.js   Voci del menu e ruoli a cui vengono mostrate
  js/ui.js            Funzioni comuni di interfaccia (elementi, messaggi, formati, menu)
  js/pagine/          Moduli pagina (home.js, tracciati.js, tracciato.js, ...)
```

## Convenzioni per le nuove pagine

1. Ogni pagina è un file HTML nella cartella `frontend/` con la stessa
   intestazione di `index.html` (collegamento "Vai al contenuto", `<nav id="navigazione">`,
   area `<div id="messaggi" aria-live="polite">`) e carica il proprio modulo:
   `<script type="module" src="js/pagine/nome-pagina.js"></script>`.
2. Il modulo della pagina chiama `inizializzaPagina()` da `js/ui.js`.
3. Le API si chiamano solo con `richiesta(servizio, percorso, opzioni)` da `js/api.js`,
   indicando il nome del servizio (`"user"`, `"booking"` o `"race"`) e il percorso
   successivo a `/api/v1`, per esempio:

   ```js
   import { richiesta } from "../api.js";
   const tracciati = await richiesta("booking", "/tracciati");
   ```

   Per le richieste protette si passa `{ autenticata: true }`; per inviare dati,
   `{ metodo: "POST", corpo: { ... } }`.
4. Gli errori arrivano come `ErroreApi`, una sottoclasse di `Error`, con le proprietà
   `message` (testo già comprensibile: il `messaggio` del formato uniforme di
   [docs/api.md](../docs/api.md) oppure un testo predefinito), `stato` (codice HTTP,
   `0` se la risposta non è arrivata), `codice` e `dettagli`. Si mostra con
   `mostraMessaggio(errore.message, "errore")`. Oltre ai codici del backend, il
   frontend usa `SERVIZIO_NON_RAGGIUNGIBILE`, `TEMPO_SCADUTO` (anche durante la
   ricezione della risposta) e `RISPOSTA_NON_VALIDA` (risposta di successo non JSON
   o JSON malformato). Una risposta senza contenuto, come `204 No Content`,
   restituisce `null`.
5. Il testo ricevuto dalle API si inserisce sempre con `textContent` (per esempio
   tramite il parametro `testo` di `crea()` in `js/ui.js`), mai con `innerHTML`.
   La protezione riguarda solo il testo: gli **attributi** passati a `crea()` non
   vengono resi sicuri. Dati provenienti dalle API o dall'utente non vanno mai
   inseriti in attributi come `on*`, `style`, `href` o `src`.
6. Quando una pagina è pronta, si inserisce il nome del suo file nella voce
   corrispondente di `js/navigazione.js` (oggi `pagina: null`, mostrata "in arrivo").
7. Indirizzi, host e porte non si scrivono nelle pagine: solo in `js/config.js`.

## Sessione e ruoli

`js/sessione.js` offre `apriSessione`, `chiudiSessione`, `ruoloCorrente`,
`utenteCorrente` e `credenzialeCorrente`. Quando il backend risponde `401` a una
richiesta autenticata, `js/api.js` chiude la sessione solo se usa ancora la
credenziale rifiutata (`chiudiSessioneSeCredenziale`): una sessione aperta nel
frattempo non viene cancellata. La sessione viene conservata tramite
`sessionStorage`, così da mantenerla durante la navigazione e il ricaricamento
delle pagine. Viene rimossa al logout, alla scadenza o quando il backend rifiuta
il token. Questa soluzione è adottata per il contesto dimostrativo del progetto.

Nella home, la sezione **Accesso rapido** mostra agli utenti autenticati i collegamenti attivi in base al ruolo (RNF-10).
Su schermi fino a `40rem` di larghezza, il menu nasconde le voci delle funzionalità in arrivo per lasciare spazio ai collegamenti disponibili.

**Le autorizzazioni effettive sono sempre verificate dal backend**.

## Provare il frontend in locale

Serve una JDK 21, che include il piccolo server di file statici `jwebserver`
(adatto a prove e sviluppo, non alla produzione). Dalla radice della repository,
con la porta 8080 libera:

```bash
jwebserver -d "$(pwd)/frontend" -b 127.0.0.1 -p 8080
```

Su Windows (PowerShell):

```powershell
jwebserver -d "$PWD\frontend" -b 127.0.0.1 -p 8080
```

Poi aprire <http://localhost:8080/>. Le pagine vanno sempre aperte tramite un
server HTTP: i moduli ES non funzionano aprendo i file direttamente dal disco.

## Container Docker (Nginx)

`Dockerfile` e `nginx.conf` creano un'immagine basata su Nginx
(`nginxinc/nginx-unprivileged`, utente non root, porta interna 8080) che serve
**soltanto i file statici**: le pagine `*.html`, `css/` e `js/`. Nginx non fa da reverse
proxy: le chiamate alle API partono dal browser verso gli indirizzi di `js/config.js`.

```bash
docker build -t kartplay/frontend:0.1.0-SNAPSHOT frontend
docker run --rm -d --name frontend -p 127.0.0.1:8080:8080 kartplay/frontend:0.1.0-SNAPSHOT
```

La configurazione di Nginx:
- accetta solo `GET` e `HEAD`, non elenca le cartelle e restituisce `404` per i
  file inesistenti o nascosti;
- invia intestazioni di sicurezza, tra cui una `Content-Security-Policy` che
  consente script e stili solo dal frontend e richieste solo verso le tre API:
  **se cambiano gli indirizzi in `js/config.js`, va aggiornato anche `connect-src`
  in `nginx.conf`**;
- disattiva la cache per le pagine HTML e per `config.js`;
- ha un `HEALTHCHECK` che verifica che `index.html` venga servito.

## Funzionalità e limiti attuali

- Sono disponibili le API di autenticazione, il catalogo, il dettaglio
  e la gestione dei tracciati.
- Il catalogo in `tracciati.html` mostra soltanto i tracciati attivi.
- Il dettaglio in `tracciato.html?id=1` è consultabile senza login.
  Il gestore può visualizzare anche i tracciati disattivati.
- In `gestione-tracciati.html` il gestore può creare, modificare e disattivare
  i tracciati. L'elenco mostra solo quelli attivi. La disattivazione conserva
  i dati e lo storico. La descrizione è obbligatoria (massimo 1000 caratteri).
- In `partecipanti.html` il gestore seleziona una gara tra quelle restituite
  da Booking. La pagina legge `GET /api/v1/gare/{garaId}/iscrizioni` dal Race
  Service. **Aggiorna elenco** ricarica le gare e mantiene la selezione se
  ancora disponibile. Senza iscritti restano visibili capienza e posti liberi.
- In `gare.html` il cliente e il gestore consultano le gare future tramite
  `GET /api/v1/gare` del Race Service. Le gare esaurite restano visibili.
  Se non ci sono gare viene mostrato un avviso. Se il servizio non risponde,
  il pulsante Riprova permette di aggiornare l'elenco.
  "Aggiorna gare" ricarica i dati senza cambiare filtro. Il filtro per le gare
  con risultati pubblicati usa `GET /api/v1/gare?periodo=CONCLUSA` e mostra
  solo le gare con `risultatiPubblicati` uguale a `true`, dalla più recente.
  Per le gare future il cliente vede lo stato da `GET /api/v1/iscrizioni/mie`.
  Con posti disponibili e senza iscrizione attiva, "Iscriviti" invia
  `POST /api/v1/gare/{garaId}/iscrizioni` senza corpo e ricarica i dati.
  In caso di rifiuto la pagina mostra il messaggio del servizio. Se lo stato
  non è verificabile (servizio non disponibile, dati non validi o più
  iscrizioni per la stessa gara), le gare restano visibili senza il pulsante.
  Al cambio di sessione la pagina scarta le risposte precedenti.
  Per le gare pubblicate "Mostra classifica" richiede
  `GET /api/v1/gare/{garaId}/classifica` e mantiene le posizioni del servizio.
  Se il servizio risponde con 403 la pagina segnala il permesso mancante.
  Con 401 la sessione scaduta viene chiusa e la pagina invita ad accedere.
- In `sessioni.html` clienti e gestori possono consultare le sessioni future
  sui tracciati attivi, filtrare per tracciato e intervallo temporale e vedere
  posti residui e stato (`Prenotabile` / `Esaurita`). I clienti possono prenotare
  un posto con il pulsante "Prenota" e vedono l'esito nella pagina.
- In `prenotazioni.html` il cliente autenticato può consultare
  le proprie prenotazioni, incluse quelle annullate, visualizzando
  tracciato, data, orario e stato.
- In `iscrizioni.html` il cliente autenticato consulta le proprie iscrizioni
  alle gare, incluse quelle annullate, con gara, tracciato, data, orario e
  stato. Prima compaiono le gare future, dalla più vicina, poi quelle passate.
- La pagina delle gare ha test automatici in `test/gare.test.js`. Usano il test
  runner di Node.js (versione 22 o successiva), senza dipendenze da installare:
  dalla cartella `frontend` eseguire `node --test`. Le risposte del Race Service
  sono simulate. `package.json` serve solo a indicare che i file sono moduli ES.
