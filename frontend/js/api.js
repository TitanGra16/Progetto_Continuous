// Accesso comune alle API REST dei microservizi (Issue #11).
//
// Tutte le pagine chiamano le API tramite `richiesta`, che:
// - ricava l'indirizzo del servizio da config.js;
// - invia e riceve JSON;
// - aggiunge l'intestazione Authorization solo per le richieste autenticate;
// - interrompe le richieste troppo lente, compresa la ricezione del corpo;
// - trasforma ogni errore in un ErroreApi con un messaggio comprensibile
//   (RNF-11), usando il formato uniforme { codice, messaggio, dettagli }
//   descritto in docs/api.md.

import { CONFIG } from "./config.js";
import { chiudiSessioneSeCredenziale, credenzialeCorrente } from "./sessione.js";

const MESSAGGI_PREDEFINITI = Object.freeze({
    400: "I dati inviati non sono validi.",
    401: "Accesso richiesto oppure sessione scaduta: effettua di nuovo l'accesso.",
    403: "Non hai i permessi necessari per questa operazione.",
    404: "La risorsa richiesta non esiste.",
    409: "L'operazione non è consentita nello stato attuale.",
    500: "Si è verificato un errore interno. Riprova più tardi.",
    503: "Il servizio è temporaneamente non disponibile. Riprova più tardi.",
});

const MESSAGGIO_NON_RAGGIUNGIBILE =
    "Il servizio non è raggiungibile. Verifica che l'applicazione sia avviata e riprova.";
const MESSAGGIO_TEMPO_SCADUTO = "Il servizio non ha risposto in tempo. Riprova più tardi.";
const MESSAGGIO_RISPOSTA_NON_VALIDA = "Il servizio ha inviato una risposta non valida. Riprova più tardi.";

/**
 * Errore di una chiamata API.
 * Proprietà: `message` (testo comprensibile da mostrare, ereditato da Error),
 * `stato` (codice HTTP, 0 se la risposta non è arrivata), `codice` e `dettagli`.
 */
export class ErroreApi extends Error {
    constructor(stato, codice, messaggio, dettagli = []) {
        super(messaggio);
        this.name = "ErroreApi";
        this.stato = stato;
        this.codice = codice;
        this.dettagli = dettagli;
    }
}

/**
 * Legge il corpo come testo e, se dichiarato JSON, lo interpreta.
 * Restituisce { vuoto, json, valido }: `vuoto` se non c'è contenuto,
 * `valido` false se il corpo non è JSON o è JSON malformato.
 */
async function leggiCorpo(risposta) {
    const testo = await risposta.text();
    if (testo.trim().length === 0) {
        return { vuoto: true, json: null, valido: true };
    }
    const tipo = risposta.headers.get("Content-Type") ?? "";
    if (!tipo.includes("application/json")) {
        return { vuoto: false, json: null, valido: false };
    }
    try {
        return { vuoto: false, json: JSON.parse(testo), valido: true };
    } catch {
        return { vuoto: false, json: null, valido: false };
    }
}

function erroreDaRisposta(stato, corpo) {
    const codice = typeof corpo?.codice === "string" ? corpo.codice : `HTTP_${stato}`;
    const messaggio =
        typeof corpo?.messaggio === "string" && corpo.messaggio.length > 0
            ? corpo.messaggio
            : MESSAGGI_PREDEFINITI[stato] ?? `Errore inatteso (HTTP ${stato}).`;
    const dettagli = Array.isArray(corpo?.dettagli) ? corpo.dettagli : [];
    return new ErroreApi(stato, codice, messaggio, dettagli);
}

/**
 * Esegue una richiesta verso un microservizio.
 *
 * @param {"user"|"booking"|"race"} servizio nome del servizio definito in config.js
 * @param {string} percorso percorso che segue "/api/v1", per esempio "/tracciati"
 * @param {{metodo?: string, corpo?: unknown, autenticata?: boolean}} [opzioni]
 * @returns {Promise<unknown>} il corpo JSON della risposta, oppure null se la risposta
 *          non ha contenuto (per esempio 204 No Content)
 * @throws {ErroreApi}
 */
export async function richiesta(servizio, percorso, { metodo = "GET", corpo, autenticata = false } = {}) {
    const base = CONFIG.api[servizio];
    if (base === undefined) {
        throw new Error(`Servizio sconosciuto: ${servizio}`);
    }
    if (!percorso.startsWith("/")) {
        throw new Error(`Il percorso deve iniziare con "/": ${percorso}`);
    }

    const intestazioni = { Accept: "application/json" };
    if (corpo !== undefined) {
        intestazioni["Content-Type"] = "application/json";
    }
    // Credenziale usata da QUESTA richiesta: serve per gestire correttamente un eventuale 401.
    let credenzialeInviata = null;
    if (autenticata) {
        credenzialeInviata = credenzialeCorrente();
        if (credenzialeInviata === null) {
            throw new ErroreApi(401, "NON_AUTENTICATO", MESSAGGI_PREDEFINITI[401]);
        }
        intestazioni.Authorization = `Bearer ${credenzialeInviata}`;
    }

    // Il timeout copre l'intera richiesta: invio, intestazioni e lettura del corpo.
    const controllo = new AbortController();
    const timer = setTimeout(() => controllo.abort(), CONFIG.timeoutRichiestaMs);
    let risposta;
    let contenuto;
    try {
        risposta = await fetch(base + percorso, {
            method: metodo,
            headers: intestazioni,
            body: corpo === undefined ? undefined : JSON.stringify(corpo),
            signal: controllo.signal,
            // La credenziale viaggia nell'intestazione Authorization, non nei cookie.
            credentials: "omit",
        });
        contenuto = await leggiCorpo(risposta);
    } catch (errore) {
        if (controllo.signal.aborted) {
            throw new ErroreApi(0, "TEMPO_SCADUTO", MESSAGGIO_TEMPO_SCADUTO);
        }
        // Il browser non distingue servizio spento, rete assente o CORS rifiutato:
        // in tutti i casi la risposta non è leggibile dalla pagina.
        throw new ErroreApi(0, "SERVIZIO_NON_RAGGIUNGIBILE", MESSAGGIO_NON_RAGGIUNGIBILE);
    } finally {
        clearTimeout(timer);
    }

    if (risposta.ok) {
        if (contenuto.vuoto) {
            return null;
        }
        if (!contenuto.valido) {
            // Risposta di successo con contenuto non JSON o JSON malformato.
            throw new ErroreApi(risposta.status, "RISPOSTA_NON_VALIDA", MESSAGGIO_RISPOSTA_NON_VALIDA);
        }
        return contenuto.json;
    }
    if (risposta.status === 401 && credenzialeInviata !== null) {
        // La credenziale inviata non è più valida: si chiude la sessione solo se è
        // ancora quella in uso (una nuova sessione aperta nel frattempo resta valida).
        chiudiSessioneSeCredenziale(credenzialeInviata);
    }
    throw erroreDaRisposta(risposta.status, contenuto.json);
}
