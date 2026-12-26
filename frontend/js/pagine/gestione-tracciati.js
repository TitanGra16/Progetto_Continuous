// Script della pagina di gestione dei tracciati (gestione-tracciati.html), UE-03.
//
// La pagina mostra i comandi soltanto al gestore, ma questo controllo serve solo
// all'interfaccia: il permesso viene verificato dal backend a ogni richiesta.
import { richiesta } from "../api.js";
import { EVENTO_SESSIONE, RUOLI, ruoloCorrente } from "../sessione.js";
import { crea, formattaNumero, inizializzaPagina, mostraMessaggio, pulisciMessaggi } from "../ui.js";

const sezioneAccesso = document.getElementById("sezione-accesso");
const sezioneGestione = document.getElementById("sezione-gestione");
const areaMessaggi = document.getElementById("messaggi");

const statoElenco = document.getElementById("stato-elenco");
const elenco = document.getElementById("elenco-tracciati");
const pulsanteRiprova = document.getElementById("pulsante-riprova");

const modulo = document.getElementById("modulo-tracciato");
const titoloModulo = document.getElementById("titolo-modulo");
const campoNome = document.getElementById("nome");
const campoDescrizione = document.getElementById("descrizione");
const campoLunghezza = document.getElementById("lunghezza");
const campoCapienza = document.getElementById("capienza");
const pulsanteSalva = document.getElementById("pulsante-salva");
const pulsanteAnnulla = document.getElementById("pulsante-annulla");

// ID del tracciato che si sta modificando; null quando il modulo serve a crearne uno nuovo.
let idInModifica = null;

// ---------- Funzioni comuni della pagina ----------

function mostraSezionePerRuolo() {
    const gestore = ruoloCorrente() === RUOLI.GESTORE;
    sezioneGestione.hidden = !gestore;
    sezioneAccesso.hidden = gestore;
}

/** Mostra l'esito di un'operazione e porta lì il focus, così è visibile anche su telefono. */
function mostraEsito(testo, tipo) {
    mostraMessaggio(testo, tipo);
    areaMessaggi.focus();
}

/** Blocca campi e pulsanti durante i caricamenti e gli invii, per evitare richieste doppie. */
function bloccaComandi(bloccati) {
    for (const comando of sezioneGestione.querySelectorAll("button, input, textarea")) {
        comando.disabled = bloccati;
    }
}

// ---------- Elenco ----------

function creaPulsanteRiga(etichetta, tracciato, azione) {
    const pulsante = crea("button", {
        classe: "pulsante pulsante--secondario",
        testo: etichetta,
        attributi: { type: "button" },
    });
    // Il nome del tracciato distingue i pulsanti per chi usa un lettore di schermo.
    pulsante.append(crea("span", { classe: "solo-lettori-schermo", testo: ` ${tracciato.nome}` }));
    pulsante.addEventListener("click", () => azione(tracciato));
    return pulsante;
}

function creaRiga(tracciato) {
    const lunghezza = formattaNumero(tracciato.lunghezzaM);
    const capienza = formattaNumero(tracciato.capienzaMassima);

    const dati = crea("div", { classe: "gestione-riga__dati" });
    dati.append(
        crea("h3", { classe: "gestione-riga__nome", testo: tracciato.nome }),
        crea("p", { classe: "gestione-riga__misure", testo: `${lunghezza} metri · capienza ${capienza} piloti` }),
    );

    const riga = crea("li", { classe: "gestione-riga" });
    riga.append(dati);

    const azioni = crea("div", { classe: "gestione-riga__azioni" });
    azioni.append(
        creaPulsanteRiga("Modifica", tracciato, iniziaModifica),
        creaPulsanteRiga("Disattiva", tracciato, disattivaTracciato),
    );
    riga.append(azioni);
    return riga;
}

function mostraElenco(tracciati) {
    elenco.replaceChildren();
    statoElenco.textContent = tracciati.length === 0 ? "Nessun tracciato attivo" : "";
    for (const tracciato of tracciati) {
        elenco.append(creaRiga(tracciato));
    }
}

/** Gli errori compaiono accanto all'elenco, per non coprire l'esito di un salvataggio. */
async function caricaElenco() {
    bloccaComandi(true);
    elenco.replaceChildren();
    pulsanteRiprova.hidden = true;
    statoElenco.textContent = "Caricamento dei tracciati…";

    try {
        const tracciati = await richiesta("booking", "/tracciati", { autenticata: true });
        if (Array.isArray(tracciati)) {
            mostraElenco(tracciati);
        } else {
            statoElenco.textContent = "Il servizio ha inviato un elenco non valido. Riprova più tardi.";
            pulsanteRiprova.hidden = false;
        }
    } catch (errore) {
        if (errore.stato === 401) {
            // La sessione è stata chiusa da api.js e l'elenco non è più visibile.
            mostraEsito(errore.message, "errore");
        }
        statoElenco.textContent = `Impossibile caricare l'elenco. ${errore.message}`;
        pulsanteRiprova.hidden = false;
    } finally {
        bloccaComandi(false);
    }
}

// ---------- Modulo ----------

/** Mostra l'errore sotto il campo, oppure lo toglie se il testo è vuoto. */
function segnalaErrore(campo, testo) {
    const errore = document.getElementById(`errore-${campo.id}`);
    errore.textContent = testo;
    errore.hidden = testo === "";
    campo.setAttribute("aria-invalid", testo === "" ? "false" : "true");
}

function togliErrori() {
    for (const campo of [campoNome, campoDescrizione, campoLunghezza, campoCapienza]) {
        segnalaErrore(campo, "");
    }
}

function leggiModulo() {
    return {
        nome: campoNome.value.trim(),
        descrizione: campoDescrizione.value.trim(),
        lunghezzaM: Number(campoLunghezza.value),
        capienzaMassima: Number(campoCapienza.value),
    };
}

function interoPositivo(numero) {
    return Number.isSafeInteger(numero) && numero > 0;
}

/** Controlla i dati, segnala gli errori e porta il focus sul primo campo sbagliato. */
function datiValidi(dati) {
    togliErrori();
    if (dati.nome === "") {
        segnalaErrore(campoNome, "Inserisci il nome del tracciato.");
    } else if (dati.nome.length > 150) {
        segnalaErrore(campoNome, "Il nome può avere al massimo 150 caratteri.");
    }
    if (dati.descrizione === "") {
        segnalaErrore(campoDescrizione, "Inserisci la descrizione del tracciato.");
    } else if (dati.descrizione.length > 1000) {
        segnalaErrore(campoDescrizione, "La descrizione può avere al massimo 1000 caratteri.");
    }
    if (!interoPositivo(dati.lunghezzaM)) {
        segnalaErrore(campoLunghezza, "La lunghezza deve essere un numero intero maggiore di zero.");
    }
    if (!interoPositivo(dati.capienzaMassima)) {
        segnalaErrore(campoCapienza, "La capienza deve essere un numero intero maggiore di zero.");
    }

    const primoErrato = modulo.querySelector('[aria-invalid="true"]');
    if (primoErrato !== null) {
        primoErrato.focus();
        return false;
    }
    return true;
}

/** Svuota il modulo e lo riporta alla creazione di un nuovo tracciato. */
function preparaCreazione() {
    idInModifica = null;
    modulo.reset();
    togliErrori();
    titoloModulo.textContent = "Nuovo tracciato";
    pulsanteSalva.textContent = "Crea tracciato";
    pulsanteAnnulla.hidden = true;
}

function iniziaModifica(tracciato) {
    pulisciMessaggi();
    togliErrori();
    idInModifica = tracciato.tracciatoId;
    campoNome.value = tracciato.nome;
    campoDescrizione.value = tracciato.descrizione;
    campoLunghezza.value = tracciato.lunghezzaM;
    campoCapienza.value = tracciato.capienzaMassima;
    titoloModulo.textContent = `Modifica di ${tracciato.nome}`;
    pulsanteSalva.textContent = "Salva modifiche";
    pulsanteAnnulla.hidden = false;
    campoNome.focus();
}

// ---------- Operazioni ----------

async function salvaTracciato(evento) {
    evento.preventDefault();
    pulisciMessaggi();
    const dati = leggiModulo();
    if (!datiValidi(dati)) {
        return;
    }

    bloccaComandi(true);
    try {
        if (idInModifica === null) {
            await richiesta("booking", "/tracciati", { metodo: "POST", corpo: dati, autenticata: true });
            mostraEsito("Tracciato creato.", "successo");
        } else {
            await richiesta("booking", `/tracciati/${idInModifica}`, { metodo: "PATCH", corpo: dati, autenticata: true });
            mostraEsito("Tracciato modificato.", "successo");
        }
        preparaCreazione();
        await caricaElenco();
    } catch (errore) {
        // Il modulo non viene svuotato: i dati si possono correggere e inviare di nuovo.
        mostraEsito(errore.message, "errore");
    } finally {
        bloccaComandi(false);
    }
}

async function disattivaTracciato(tracciato) {
    pulisciMessaggi();
    const confermato = window.confirm(
        `Disattivare il tracciato "${tracciato.nome}"? Scomparirà dall’elenco, ma i dati e lo storico saranno conservati.`,
    );
    if (!confermato) {
        return;
    }

    bloccaComandi(true);
    try {
        await richiesta("booking", `/tracciati/${tracciato.tracciatoId}`, { metodo: "DELETE", autenticata: true });
        mostraEsito("Tracciato disattivato.", "successo");
        if (idInModifica === tracciato.tracciatoId) {
            preparaCreazione();
        }
        await caricaElenco();
    } catch (errore) {
        mostraEsito(errore.message, "errore");
    } finally {
        bloccaComandi(false);
    }
}

// ---------- Avvio della pagina ----------

inizializzaPagina();
mostraSezionePerRuolo();
// Se la sessione scade o viene chiusa, la gestione viene nascosta subito.
document.addEventListener(EVENTO_SESSIONE, mostraSezionePerRuolo);
modulo.addEventListener("submit", salvaTracciato);
pulsanteAnnulla.addEventListener("click", () => {
    pulisciMessaggi();
    preparaCreazione();
});
pulsanteRiprova.addEventListener("click", async () => {
    await caricaElenco();
    if (!sezioneGestione.hidden) {
        const destinazione = pulsanteRiprova.hidden ? document.getElementById("titolo-elenco") : pulsanteRiprova;
        destinazione.focus();
    }
});

if (ruoloCorrente() === RUOLI.GESTORE) {
    caricaElenco();
}
