import { richiesta } from "../api.js";
import { EVENTO_SESSIONE, RUOLI, ruoloCorrente } from "../sessione.js";
import { crea, formattaDataOra, inizializzaPagina } from "../ui.js";

const selettore = document.getElementById("gara");
const aggiorna = document.getElementById("aggiorna");
const stato = document.getElementById("stato");
const gestione = document.getElementById("gestione");
const riepilogo = document.getElementById("riepilogo");
const piloti = document.getElementById("piloti");
const secondi = new Intl.NumberFormat("it-IT", { minimumFractionDigits: 3, maximumFractionDigits: 3 });
let gare = [];
let versione = 0;

function garaValida(gara) {
    return Number.isSafeInteger(gara?.garaId) && gara.garaId > 0
        && typeof gara.nome === "string" && gara.nome.trim() !== ""
        && typeof gara.nomeTracciato === "string" && gara.nomeTracciato.trim() !== ""
        && typeof gara.dataOraInizio === "string" && Number.isFinite(Date.parse(gara.dataOraInizio));
}

function elencoValido(dati, id) {
    return dati?.garaId === id && Array.isArray(dati.partecipanti)
        && Number.isSafeInteger(dati.capienza) && dati.capienza > 0
        && dati.numeroIscritti === dati.partecipanti.length
        && dati.postiDisponibili === Math.max(0, dati.capienza - dati.numeroIscritti)
        && dati.partecipanti.every(p => typeof p?.nome === "string" && typeof p.cognome === "string"
            && (p.tempoMiglioreMs == null || (Number.isSafeInteger(p.tempoMiglioreMs) && p.tempoMiglioreMs > 0)));
}

function mostra(gara, dati) {
    document.getElementById("titolo-gara").textContent = gara.nome;
    document.getElementById("dettagli").textContent = gara.nomeTracciato + " - " + formattaDataOra(gara.dataOraInizio);
    document.getElementById("iscritti").textContent = dati.numeroIscritti;
    document.getElementById("capienza").textContent = dati.capienza;
    const liberi = document.getElementById("liberi");
    liberi.textContent = dati.postiDisponibili;
    liberi.classList.toggle("esauriti", dati.postiDisponibili === 0);

    for (const pilota of dati.partecipanti) {
        const riga = crea("tr");
        const tempo = pilota.tempoMiglioreMs;
        riga.append(crea("td", { testo: pilota.nome + " " + pilota.cognome }),
            crea("td", { testo: tempo == null ? "\u2014" : secondi.format(tempo / 1000) + " s" }));
        piloti.append(riga);
    }
    document.getElementById("tabella").hidden = dati.numeroIscritti === 0;
    document.getElementById("vuoto").hidden = dati.numeroIscritti !== 0;
    document.getElementById("legenda").hidden = !dati.partecipanti.some(p => p.tempoMiglioreMs == null);
    riepilogo.hidden = false;
    stato.textContent = "";
}

async function carica(ricaricaGare) {
    // Una risposta tardiva non deve sostituire la gara appena selezionata.
    const corrente = ++versione;
    riepilogo.hidden = true;
    piloti.replaceChildren();
    if (ruoloCorrente() !== RUOLI.GESTORE) {
        gestione.hidden = true;
        selettore.replaceChildren();
        gare = [];
        stato.textContent = "Pagina riservata al gestore.";
        return;
    }
    gestione.hidden = false;
    aggiorna.disabled = true;
    stato.textContent = "Caricamento in corso...";
    try {
        if (ricaricaGare) {
            const precedente = selettore.value;
            selettore.disabled = true;
            const elenco = await richiesta("booking", "/gare", { autenticata: true });
            if (corrente !== versione) return;
            if (!Array.isArray(elenco) || !elenco.every(garaValida)) throw new Error();
            gare = elenco;
            selettore.replaceChildren(...gare.map(g => crea("option", {
                testo: g.nome + " - " + formattaDataOra(g.dataOraInizio),
                attributi: { value: String(g.garaId) },
            })));
            if (gare.some(g => String(g.garaId) === precedente)) selettore.value = precedente;
            selettore.disabled = gare.length === 0;
        }
        const gara = gare.find(g => String(g.garaId) === selettore.value);
        if (!gara) {
            stato.textContent = "Nessuna gara disponibile.";
            return;
        }
        const dati = await richiesta("race", "/gare/" + gara.garaId + "/iscrizioni", { autenticata: true });
        if (corrente !== versione) return;
        if (!elencoValido(dati, gara.garaId)) throw new Error();
        mostra(gara, dati);
    } catch (errore) {
        if (corrente !== versione) return;
        if (errore.stato === 403) {
            gestione.hidden = true;
            stato.textContent = "Accesso negato. Pagina riservata al gestore.";
        } else {
            stato.textContent = errore.stato === 404 ? "Gara non trovata. Aggiorna l'elenco."
                : "Impossibile caricare i dati. Riprova con Aggiorna elenco.";
        }
    } finally {
        if (corrente === versione) aggiorna.disabled = false;
    }
}

inizializzaPagina();
selettore.addEventListener("change", () => carica(false));
aggiorna.addEventListener("click", () => carica(true));
document.addEventListener(EVENTO_SESSIONE, () => carica(true));
carica(true);
