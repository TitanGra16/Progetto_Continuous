// Test della pagina gare.html (TA-03.01). Si avviano dalla cartella frontend con: node --test
// Eseguono il vero js/pagine/gare.js: browser e risposte del Race Service sono simulati.
import assert from "node:assert/strict";
import { test } from "node:test";

/** Versione minima di un elemento HTML, con le sole funzioni usate dalla pagina. */
class Elemento extends EventTarget {
    children = [];
    disabled = false;
    hidden = false;
    append(...figli) { this.children.push(...figli); }
    replaceChildren(...figli) { this.children = figli; }
    setAttribute() {}
    removeAttribute() {}
    focus() {}
    click() { this.dispatchEvent(new Event("click")); }
}

function testo(elemento) {
    let risultato = elemento.textContent ?? "";
    for (const figlio of elemento.children) {
        risultato += " " + testo(figlio);
    }
    return risultato;
}

function trovaPulsante(elemento, etichetta) {
    if (elemento.textContent === etichetta) return elemento;
    for (const figlio of elemento.children) {
        const trovato = trovaPulsante(figlio, etichetta);
        if (trovato) return trovato;
    }
    return null;
}

/** I controlli sono disabilitati finché la richiesta è in corso. */
async function attendi(controllo) {
    do {
        await new Promise(setImmediate);
    } while (controllo.disabled);
}

const PISTA = { nomeTracciato: "Pista Junior", capienza: 8, dataOraInizio: "2099-05-01T10:00:00Z" };
let numeroPagina = 0;

/** Apre la pagina con un ruolo; `risposte` contiene [stato, corpo] per ogni richiesta. */
async function apriPagina(ruolo, risposte) {
    const elementi = {};
    const richieste = [];
    globalThis.window = new EventTarget();
    globalThis.document = new EventTarget();
    document.createElement = () => new Elemento();
    document.getElementById = (id) => {
        if (id === "navigazione") return null;
        elementi[id] ??= new Elemento();
        return elementi[id];
    };
    document.getElementById("periodo").value = "FUTURA";
    globalThis.fetch = async (indirizzo, opzioni) => {
        const richiesta = opzioni.method + " " + indirizzo.split("/api/v1")[1];
        richieste.push(richiesta);
        const [stato, corpo] = await risposte[richiesta];
        return Response.json(corpo, { status: stato });
    };

    const sessione = await import("../js/sessione.js");
    sessione.apriSessione({
        utenteId: 1, ruolo, credenzialeAccesso: "prova", dataScadenza: "2099-01-01T00:00:00Z",
    });
    // Il parametro finale fa rieseguire lo script della pagina a ogni test.
    numeroPagina++;
    await import("../js/pagine/gare.js?prova=" + numeroPagina);
    return { ...elementi, elenco: elementi["elenco-gare"], richieste, sessione };
}

test("prima iscrizione (201): se lo stato non si aggiorna, conserva la conferma e impedisce un secondo invio", async () => {
    const gara = { ...PISTA, garaId: 7, nome: "Trofeo", postiDisponibili: 8 };
    const risposte = {
        "GET /gare": [200, [gara]],
        "GET /iscrizioni/mie": [200, []],
        "POST /gare/7/iscrizioni": [201, { iscrizioneId: 1, garaId: 7, stato: "CONFERMATA" }],
    };
    const pagina = await apriPagina("CLIENTE", risposte);
    await attendi(pagina.riprova);
    risposte["GET /gare"] = [200, [{ ...gara, postiDisponibili: 7 }]];
    risposte["GET /iscrizioni/mie"] = [503, {}];
    trovaPulsante(pagina.elenco, "Iscriviti").click();
    await attendi(pagina.riprova);

    assert.match(testo(pagina.messaggi), /Iscrizione confermata per Trofeo/);
    assert.match(testo(pagina.elenco), /7 su 8/);
    assert.match(pagina.stato.textContent, /Stato iscrizioni non disponibile/);
    assert.equal(trovaPulsante(pagina.elenco, "Iscriviti"), null);
});

test("il cliente si iscrive una sola volta e vede posti e stato aggiornati", async () => {
    const gara = { ...PISTA, garaId: 7, nome: "Trofeo", postiDisponibili: 1 };
    const risposte = {
        "GET /gare": [200, [gara]],
        "GET /iscrizioni/mie": [200, [{ garaId: 7, stato: "ANNULLATA" }]],
        "POST /gare/7/iscrizioni": [200, { iscrizioneId: 3, garaId: 7, stato: "CONFERMATA" }],
    };
    const pagina = await apriPagina("CLIENTE", risposte);
    await attendi(pagina.riprova);
    assert.match(testo(pagina.elenco), /Posti liberi · 1 su 8.*Iscrizione annullata/);

    const iscriviti = trovaPulsante(pagina.elenco, "Iscriviti di nuovo");
    risposte["GET /gare"] = [200, [{ ...gara, postiDisponibili: 0 }]];
    risposte["GET /iscrizioni/mie"] = [200, [{ garaId: 7, stato: "CONFERMATA" }]];
    iscriviti.click();
    iscriviti.click();
    await attendi(pagina.riprova);

    const invii = pagina.richieste.filter((richiesta) => richiesta.startsWith("POST"));
    assert.equal(invii.length, 1);
    assert.match(testo(pagina.elenco), /Esaurita · 0 su 8.*Iscrizione confermata/);
    assert.match(testo(pagina.messaggi), /Iscrizione confermata per Trofeo/);
});

test("un rifiuto mostra il messaggio del servizio e una gara esaurita non ha il pulsante", async () => {
    const libera = { ...PISTA, garaId: 7, nome: "Trofeo", postiDisponibili: 1 };
    const esaurita = { ...PISTA, garaId: 8, nome: "Coppa", postiDisponibili: 0 };
    const risposte = {
        "GET /gare": [200, [libera]],
        "GET /iscrizioni/mie": [200, []],
        "POST /gare/7/iscrizioni": [409, { codice: "POSTI_ESAURITI", messaggio: "Non ci sono posti disponibili." }],
    };
    const pagina = await apriPagina("CLIENTE", risposte);
    await attendi(pagina.riprova);
    const iscriviti = trovaPulsante(pagina.elenco, "Iscriviti");
    risposte["GET /gare"] = [200, [esaurita]];
    iscriviti.click();
    await attendi(pagina.riprova);

    assert.match(testo(pagina.messaggi), /Non ci sono posti disponibili/);
    assert.match(testo(pagina.elenco), /Coppa.*Esaurita/);
    assert.equal(trovaPulsante(pagina.elenco, "Iscriviti"), null);
});

test("senza lo stato delle iscrizioni le gare restano visibili ma non ci si può iscrivere", async () => {
    const pagina = await apriPagina("CLIENTE", {
        "GET /gare": [200, [{ ...PISTA, garaId: 7, nome: "Trofeo", postiDisponibili: 3 }]],
        "GET /iscrizioni/mie": [503, {}],
    });
    await attendi(pagina.riprova);

    assert.match(testo(pagina.elenco), /Trofeo/);
    assert.equal(trovaPulsante(pagina.elenco, "Iscriviti"), null);
    assert.match(pagina.stato.textContent, /Stato iscrizioni non disponibile/);
});

test("un 403 distingue i permessi sulle gare da quelli sulle iscrizioni", async () => {
    const risposte = { "GET /gare": [403, {}] };
    const pagina = await apriPagina("CLIENTE", risposte);
    await attendi(pagina.riprova);
    assert.match(pagina.stato.textContent, /permessi per consultare le gare/);
    risposte["GET /gare"] = [200, [{ ...PISTA, garaId: 7, nome: "Trofeo", postiDisponibili: 3 }]];
    risposte["GET /iscrizioni/mie"] = [403, {}];
    pagina.riprova.click();
    await attendi(pagina.riprova);
    assert.match(pagina.stato.textContent, /permessi per consultare le tue iscrizioni/);
    assert.match(testo(pagina.elenco), /Trofeo/);
    assert.equal(trovaPulsante(pagina.elenco, "Iscriviti"), null);
});

test("mostra solo gare con risultati pubblicati e la classifica con i pari merito", async () => {
    const risposte = {
        "GET /gare": [200, []],
        "GET /gare?periodo=CONCLUSA": [200, [
            { ...PISTA, garaId: 5, nome: "Pubblicata", postiDisponibili: 0, risultatiPubblicati: true },
            { ...PISTA, garaId: 6, nome: "Riservata", postiDisponibili: 0, risultatiPubblicati: false },
        ]],
        "GET /gare/5/classifica": [200, [
            { posizione: 1, nome: "Ada", cognome: "Rossi", tempoMiglioreMs: 60701 },
            { posizione: 2, nome: "Luca", cognome: "Verdi", tempoMiglioreMs: 61150 },
            { posizione: 2, nome: "Sara", cognome: "Neri", tempoMiglioreMs: 61150 },
            { posizione: 4, nome: "Paolo", cognome: "Bianchi", tempoMiglioreMs: 62008 },
        ]],
    };
    const pagina = await apriPagina("GESTORE", risposte);
    await attendi(pagina.riprova);
    assert.match(pagina.stato.textContent, /Non ci sono gare in programma/);

    pagina.periodo.value = "CONCLUSA";
    pagina.periodo.dispatchEvent(new Event("change"));
    await attendi(pagina.riprova);
    assert.match(testo(pagina.elenco), /Pubblicata/);
    assert.doesNotMatch(testo(pagina.elenco), /Riservata/);

    const mostra = trovaPulsante(pagina.elenco, "Mostra classifica");
    mostra.click();
    await attendi(mostra);
    const classifica = testo(pagina.elenco).replace(/\s+/g, " ");
    risposte["GET /gare/5/classifica"] = [200, [null]];
    mostra.click();
    await attendi(mostra);
    assert.match(testo(pagina.elenco), /Classifica non disponibile/);
    assert.match(classifica, /1° Ada Rossi 60,701 s 2° Luca Verdi 61,150 s 2° Sara Neri 61,150 s 4° Paolo Bianchi 62,008 s/);
});

test("se il servizio non risponde si può riprovare, se la sessione è scaduta si torna all'accesso", async () => {
    const risposte = { "GET /gare": [503, {}] };
    const pagina = await apriPagina("GESTORE", risposte);
    await attendi(pagina.riprova);
    assert.match(pagina.stato.textContent, /Impossibile caricare le gare/);
    assert.equal(pagina.riprova.textContent, "Riprova");

    risposte["GET /gare"] = [401, { codice: "NON_AUTENTICATO" }];
    pagina.riprova.click();
    await attendi(pagina.riprova);
    assert.equal(pagina.accesso.hidden, false);
    assert.equal(pagina["filtri-gare"].hidden, true);
});

test("una risposta arrivata dopo l'uscita non viene mostrata", async () => {
    let rispondi;
    const pagina = await apriPagina("CLIENTE", {
        "GET /gare": new Promise((risolvi) => { rispondi = risolvi; }),
    });
    pagina.sessione.chiudiSessione();
    rispondi([200, [{ ...PISTA, garaId: 7, nome: "Trofeo", postiDisponibili: 3 }]]);
    await attendi(pagina.riprova);

    assert.equal(pagina.elenco.children.length, 0);
    assert.equal(pagina.accesso.hidden, false);
});
