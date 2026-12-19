// Interfaccia comune della sessione dell'utente (Issue #11).
//
// Espone le funzioni che le pagine useranno per conoscere l'utente collegato
// e il suo ruolo, senza sapere DOVE la credenziale viene conservata.
//
// PERSISTENZA NON ANCORA DECISA: dove conservare la credenziale di accesso
// (memoria, sessionStorage, localStorage, cookie gestito dal server, ...)
// va concordato dal gruppo con la UE-05, tenendo conto delle raccomandazioni
// OWASP. Per ora la sessione resta soltanto in memoria: si perde ricaricando
// la pagina o passando a un'altra pagina. Quando sarà decisa la persistenza,
// cambierà solo l'implementazione interna di questo modulo.
//
// Il ruolo serve esclusivamente a presentare l'interfaccia (per esempio a
// mostrare le voci di menu pertinenti): le autorizzazioni effettive sono
// sempre verificate dal backend.

export const RUOLI = Object.freeze({
    VISITATORE: "VISITATORE",
    CLIENTE: "CLIENTE",
    GESTORE: "GESTORE",
});

/** Evento emesso su `document` quando la sessione viene aperta o chiusa. */
export const EVENTO_SESSIONE = "kartplay:sessione";

let sessioneCorrente = null;

function notificaCambiamento() {
    document.dispatchEvent(new CustomEvent(EVENTO_SESSIONE));
}

function scaduta(sessione) {
    return Date.parse(sessione.dataScadenza) <= Date.now();
}

/**
 * Registra la sessione restituita dallo User Service dopo l'accesso
 * (POST /api/v1/autenticazione/accesso, vedere docs/api.md).
 */
export function apriSessione({ utenteId, ruolo, credenzialeAccesso, dataScadenza }) {
    if (ruolo !== RUOLI.CLIENTE && ruolo !== RUOLI.GESTORE) {
        throw new Error(`Ruolo non valido: ${ruolo}`);
    }
    if (typeof credenzialeAccesso !== "string" || credenzialeAccesso.length === 0) {
        throw new Error("Credenziale di accesso mancante");
    }
    if (Number.isNaN(Date.parse(dataScadenza))) {
        throw new Error("Data di scadenza non valida");
    }
    sessioneCorrente = Object.freeze({ utenteId, ruolo, credenzialeAccesso, dataScadenza });
    notificaCambiamento();
}

/** Dimentica la sessione locale (per esempio dopo il logout o un 401). */
export function chiudiSessione() {
    if (sessioneCorrente !== null) {
        sessioneCorrente = null;
        notificaCambiamento();
    }
}

/**
 * Chiude la sessione solo se usa ancora la credenziale indicata.
 * Serve quando il backend rifiuta una credenziale (401): se nel frattempo è stata
 * aperta una nuova sessione, la risposta relativa a quella vecchia non la cancella.
 */
export function chiudiSessioneSeCredenziale(credenziale) {
    if (sessioneCorrente !== null && sessioneCorrente.credenzialeAccesso === credenziale) {
        chiudiSessione();
    }
}

function sessioneValida() {
    if (sessioneCorrente !== null && scaduta(sessioneCorrente)) {
        chiudiSessione();
    }
    return sessioneCorrente;
}

/** Ruolo corrente; VISITATORE se nessun utente è collegato. */
export function ruoloCorrente() {
    return sessioneValida()?.ruolo ?? RUOLI.VISITATORE;
}

/** Identificativo dell'utente collegato, oppure null. */
export function utenteCorrente() {
    return sessioneValida()?.utenteId ?? null;
}

/** Credenziale da inviare nell'intestazione Authorization, oppure null. Usata solo da api.js. */
export function credenzialeCorrente() {
    return sessioneValida()?.credenzialeAccesso ?? null;
}
