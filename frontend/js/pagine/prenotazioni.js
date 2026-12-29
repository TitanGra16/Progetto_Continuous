// Script della pagina "Le mie prenotazioni" (UE-09).
import { richiesta } from "../api.js";
import { pulsanteAnnullamento } from "./annullamento.js";
import { EVENTO_SESSIONE, ruoloCorrente, RUOLI } from "../sessione.js";
import { crea, inizializzaPagina } from "../ui.js";

const elenco = document.getElementById("elenco-prenotazioni");
const stato = document.getElementById("stato");

const formatoData = new Intl.DateTimeFormat("it-IT", { dateStyle: "medium" });
const formatoOra = new Intl.DateTimeFormat("it-IT", { timeStyle: "short" });

function creaDato(etichetta, valore) {
    const contenitore = crea("div", { classe: "sessione-scheda__dato" });
    contenitore.append(crea("dt", { testo: etichetta }));
    contenitore.append(crea("dd", { testo: valore }));
    return contenitore;
}

function formattaStato(statoPrenotazione) {
    if (statoPrenotazione === "CONFERMATA") {
        return { etichetta: "Confermata", classeBadge: "sessione-badge sessione-badge--prenotabile", annullata: false };
    }
    if (statoPrenotazione === "ANNULLATA") {
        return { etichetta: "Annullata", classeBadge: "sessione-badge prenotazione-badge--annullata", annullata: true };
    }
    return {
        etichetta: typeof statoPrenotazione === "string" && statoPrenotazione.length > 0 ? statoPrenotazione : "—",
        classeBadge: "sessione-badge",
        annullata: false,
    };
}

function analizzaData(valore) {
    if (typeof valore !== "string" || valore.trim().length === 0) {
        return null;
    }
    const data = new Date(valore);
    return Number.isNaN(data.getTime()) ? null : data;
}

function creaSchedaPrenotazione(prenotazione) {
    const inizio = analizzaData(prenotazione?.dataOraInizio);
    const fine = analizzaData(prenotazione?.dataOraFine);

    const dataTesto = inizio ? formatoData.format(inizio) : "—";
    const orarioTesto = inizio && fine
        ? `${formatoOra.format(inizio)} – ${formatoOra.format(fine)}`
        : inizio
            ? formatoOra.format(inizio)
            : "—";

    const infoStato = formattaStato(prenotazione?.stato);

    const scheda = crea("article", {
        classe: infoStato.annullata ? "sessione-scheda prenotazione-scheda--annullata" : "sessione-scheda",
    });

    const intestazione = crea("div", { classe: "sessione-scheda__intestazione" });
    intestazione.append(crea("h2", {
        classe: "sessione-scheda__tracciato",
        testo: prenotazione?.nomeTracciato ?? "Tracciato",
    }));
    intestazione.append(crea("span", {
        classe: infoStato.classeBadge,
        testo: infoStato.etichetta,
    }));
    scheda.append(intestazione);

    const dati = crea("dl", { classe: "sessione-scheda__dati" });
    dati.append(creaDato("Data", dataTesto));
    dati.append(creaDato("Orario", orarioTesto));
    scheda.append(dati);
    if (prenotazione?.stato === "CONFERMATA" && inizio && inizio.getTime() > Date.now()) {
        scheda.append(pulsanteAnnullamento(prenotazione.prenotazioneId, caricaPrenotazioni));
    }

    return scheda;
}

function mostraPrenotazioni(prenotazioni) {
    if (prenotazioni.length === 0) {
        elenco.replaceChildren();
        stato.textContent = "Non hai ancora effettuato alcuna prenotazione.";
        return;
    }

    stato.textContent = "";
    elenco.replaceChildren(...prenotazioni.map(creaSchedaPrenotazione));
}

async function caricaPrenotazioni() {
    if (ruoloCorrente() !== RUOLI.CLIENTE) {
        stato.textContent = "Pagina riservata ai clienti.";
        elenco.replaceChildren();
        return false;
    }

    stato.textContent = "Caricamento delle prenotazioni…";

    try {
        const prenotazioni = await richiesta(
            "booking",
            "/prenotazioni/mie",
            { autenticata: true }
        );

        if (!Array.isArray(prenotazioni)) {
            throw new Error("Risposta non valida.");
        }

        mostraPrenotazioni(prenotazioni);
        return true;

    } catch (errore) {
        elenco.replaceChildren();
        stato.textContent = errore.message;
        return false;
    }
}

inizializzaPagina();
document.addEventListener(EVENTO_SESSIONE, caricaPrenotazioni);
caricaPrenotazioni();
