// Script della pagina "Le mie iscrizioni" (UE-17).
import { richiesta } from "../api.js";
import { EVENTO_SESSIONE, ruoloCorrente, RUOLI } from "../sessione.js";
import { crea, inizializzaPagina } from "../ui.js";

const elenco = document.getElementById("elenco-iscrizioni");
const stato = document.getElementById("stato");

const formatoData = new Intl.DateTimeFormat("it-IT", { dateStyle: "medium" });
const formatoOra = new Intl.DateTimeFormat("it-IT", { timeStyle: "short" });
let versione = 0;

function creaDato(etichetta, valore) {
    const contenitore = crea("div", { classe: "sessione-scheda__dato" });
    contenitore.append(crea("dt", { testo: etichetta }), crea("dd", { testo: valore }));
    return contenitore;
}

function creaScheda(iscrizione) {
    const inizio = new Date(iscrizione.dataOraInizio);
    const fine = new Date(iscrizione.dataOraFine);
    const annullata = iscrizione.stato === "ANNULLATA";

    const scheda = crea("article", {
        classe: annullata ? "sessione-scheda prenotazione-scheda--annullata" : "sessione-scheda",
    });

    const intestazione = crea("div", { classe: "sessione-scheda__intestazione" });
    intestazione.append(
        crea("h2", { classe: "sessione-scheda__tracciato", testo: iscrizione.nomeGara }),
        crea("span", {
            classe: annullata
                ? "sessione-badge prenotazione-badge--annullata"
                : "sessione-badge sessione-badge--prenotabile",
            testo: annullata ? "Annullata" : "Confermata",
        }),
    );

    const dati = crea("dl", { classe: "sessione-scheda__dati" });
    dati.append(
        creaDato("Tracciato", iscrizione.nomeTracciato),
        creaDato("Data", formatoData.format(inizio)),
        creaDato("Orario", `${formatoOra.format(inizio)} – ${formatoOra.format(fine)}`),
    );

    scheda.append(intestazione, dati);
    return scheda;
}

async function caricaIscrizioni() {
    // Se la sessione cambia durante il caricamento, la risposta tardiva va scartata.
    const corrente = ++versione;
    elenco.replaceChildren();
    const ruolo = ruoloCorrente();
    if (ruolo !== RUOLI.CLIENTE) {
        stato.textContent = ruolo === RUOLI.VISITATORE
            ? "Accedi per consultare le tue iscrizioni."
            : "Pagina riservata ai clienti.";
        return;
    }

    stato.textContent = "Caricamento delle iscrizioni…";
    try {
        // L'ordine è già quello deciso dal Race Service.
        const iscrizioni = await richiesta("race", "/iscrizioni/mie", { autenticata: true });
        if (corrente !== versione) return;
        elenco.replaceChildren(...iscrizioni.map(creaScheda));
        stato.textContent = iscrizioni.length === 0 ? "Non hai ancora effettuato alcuna iscrizione." : "";
    } catch (errore) {
        if (corrente !== versione) return;
        stato.textContent = errore.message;
    }
}

inizializzaPagina();
document.addEventListener(EVENTO_SESSIONE, caricaIscrizioni);
caricaIscrizioni();
