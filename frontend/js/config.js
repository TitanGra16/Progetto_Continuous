// Configurazione del frontend di Kart Play (Issue #11).
//
// Questo è l'UNICO file che contiene gli indirizzi delle API dei microservizi.
// Le pagine non scrivono mai host o porte: chiamano le API tramite js/api.js
// indicando soltanto il nome del servizio ("user", "booking" o "race").
//
// Gli indirizzi seguono docs/architecture.md: il browser chiama direttamente
// i tre servizi, senza API Gateway né reverse proxy, sulle porte pubblicate
// soltanto su localhost. Se in futuro le porte locali cambiassero (per esempio
// tramite il file .env di Docker Compose), andrà aggiornato anche questo file.

export const CONFIG = Object.freeze({
    api: Object.freeze({
        user: "http://localhost:8081/api/v1",
        booking: "http://localhost:8082/api/v1",
        race: "http://localhost:8083/api/v1",
    }),
    // Tempo massimo di attesa di una risposta, in millisecondi.
    timeoutRichiestaMs: 10000,
});
