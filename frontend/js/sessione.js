// Gestione della sessione utente nel frontend.
//
// La sessione è salvata in sessionStorage per mantenerla tra le pagine fino
// al logout, alla scadenza o alla chiusura della scheda.
// Nota di sicurezza (demo locale): sessionStorage è leggibile da JavaScript
// in caso di XSS; in produzione reale sarebbero preferibili cookie HttpOnly.
// Il ruolo serve solo per il menu: i permessi sono verificati dal backend.

export const RUOLI = Object.freeze({
    VISITATORE: "VISITATORE",
    CLIENTE: "CLIENTE",
    GESTORE: "GESTORE",
});

/** Evento inviato su document quando la sessione cambia. */
export const EVENTO_SESSIONE = "kartplay:sessione";

const CHIAVE_STORAGE = "kartplay.sessione";

function notificaCambiamento() {
    document.dispatchEvent(new CustomEvent(EVENTO_SESSIONE));
}

function scaduta(sessione) {
    return Date.parse(sessione.dataScadenza) <= Date.now();
}

function creaSessione({ utenteId, ruolo, credenzialeAccesso, dataScadenza } = {}) {
    if (ruolo !== RUOLI.CLIENTE && ruolo !== RUOLI.GESTORE) {
        throw new Error(`Ruolo non valido: ${ruolo}`);
    }
    if (typeof credenzialeAccesso !== "string" || credenzialeAccesso.length === 0) {
        throw new Error("Credenziale di accesso mancante");
    }
    if (Number.isNaN(Date.parse(dataScadenza))) {
        throw new Error("Data di scadenza non valida");
    }
    return Object.freeze({ utenteId, ruolo, credenzialeAccesso, dataScadenza });
}

function salvaInStorage(sessione) {
    try {
        window.sessionStorage.setItem(CHIAVE_STORAGE, JSON.stringify(sessione));
    } catch {
        // Se sessionStorage non è disponibile, la sessione resta solo in memoria.
    }
}

function rimuoviDaStorage() {
    try {
        window.sessionStorage.removeItem(CHIAVE_STORAGE);
    } catch {
        // Ignora eventuali errori di accesso allo storage.
    }
}

function leggiDaStorage() {
    try {
        const salvata = window.sessionStorage.getItem(CHIAVE_STORAGE);
        if (salvata === null) {
            return null;
        }
        const sessione = creaSessione(JSON.parse(salvata));
        if (scaduta(sessione)) {
            rimuoviDaStorage();
            return null;
        }
        return sessione;
    } catch {
        rimuoviDaStorage();
        return null;
    }
}

let sessioneCorrente = leggiDaStorage();

/** Salva la sessione ricevuta dopo il login. */
export function apriSessione(dati) {
    sessioneCorrente = creaSessione(dati);
    salvaInStorage(sessioneCorrente);
    notificaCambiamento();
}

/** Rimuove la sessione locale (logout, scadenza o 401). */
export function chiudiSessione() {
    rimuoviDaStorage();
    if (sessioneCorrente !== null) {
        sessioneCorrente = null;
        notificaCambiamento();
    }
}

/** Chiude la sessione solo se usa ancora il token rifiutato dal backend (401). */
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

/** Restituisce il ruolo corrente, oppure VISITATORE se non autenticato. */
export function ruoloCorrente() {
    return sessioneValida()?.ruolo ?? RUOLI.VISITATORE;
}

/** Restituisce l'ID dell'utente autenticato, oppure null. */
export function utenteCorrente() {
    return sessioneValida()?.utenteId ?? null;
}

/** Restituisce il token per l'header Authorization, oppure null. */
export function credenzialeCorrente() {
    return sessioneValida()?.credenzialeAccesso ?? null;
}
