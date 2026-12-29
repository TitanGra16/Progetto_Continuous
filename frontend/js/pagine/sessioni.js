// Script della pagina delle sessioni future: consultazione (UE-07) e prenotazione (UE-08).
import { richiesta } from "../api.js";
import { EVENTO_SESSIONE, RUOLI, ruoloCorrente } from "../sessione.js";
import {
    crea,
    formattaNumero,
    inizializzaPagina,
    mostraMessaggio,
    pulisciMessaggi,
} from "../ui.js";

const sezioneCaricamento = document.getElementById("sezione-caricamento");
const sezioneErrore = document.getElementById("sezione-errore");
const linkAccesso = document.getElementById("link-accesso");
const sezioneSessioni = document.getElementById("sezione-sessioni");
const moduloFiltri = document.getElementById("modulo-filtri");
const filtroTracciato = document.getElementById("filtro-tracciato");
const filtroDa = document.getElementById("filtro-da");
const filtroA = document.getElementById("filtro-a");
const pulsanteFiltra = document.getElementById("pulsante-filtra");
const pulsanteAzzera = document.getElementById("pulsante-azzera");

const formatoData = new Intl.DateTimeFormat("it-IT", { dateStyle: "medium" });
const formatoOra = new Intl.DateTimeFormat("it-IT", { timeStyle: "short" });

function sessioneValida(s) {
    return s !== null
        && typeof s === "object"
        && !Array.isArray(s)
        && Number.isSafeInteger(s.sessioneId)
        && Number.isSafeInteger(s.tracciatoId)
        && typeof s.nomeTracciato === "string"
        && !Number.isNaN(Date.parse(s.dataOraInizio))
        && !Number.isNaN(Date.parse(s.dataOraFine))
        && Number.isInteger(s.capienza)
        && Number.isInteger(s.postiOccupati)
        && Number.isInteger(s.postiDisponibili)
        && typeof s.prenotabile === "boolean";
}

function mostraErrore(titolo, testo, mostraLinkAccesso = false) {
    document.getElementById("titolo-errore").textContent = titolo;
    document.getElementById("testo-errore").textContent = testo;
    linkAccesso.hidden = !mostraLinkAccesso;
    sezioneCaricamento.hidden = true;
    sezioneSessioni.hidden = true;
    sezioneErrore.hidden = false;
}

function creaDato(etichetta, valore) {
    const contenitore = crea("div", { classe: "sessione-scheda__dato" });
    contenitore.append(crea("dt", { testo: etichetta }));
    contenitore.append(crea("dd", { testo: valore }));
    return contenitore;
}

function creaSchedaSessione(sessione) {
    const inizio = new Date(sessione.dataOraInizio);
    const fine = new Date(sessione.dataOraFine);
    const durataMinuti = Math.round((fine.getTime() - inizio.getTime()) / 60_000);

    const scheda = crea("article", { classe: "sessione-scheda" });

    const intestazione = crea("div", { classe: "sessione-scheda__intestazione" });
    intestazione.append(crea("h2", {
        classe: "sessione-scheda__tracciato",
        testo: sessione.nomeTracciato,
    }));
    intestazione.append(crea("span", {
        classe: sessione.prenotabile
            ? "sessione-badge sessione-badge--prenotabile"
            : "sessione-badge sessione-badge--esaurita",
        testo: sessione.prenotabile ? "Prenotabile" : "Esaurita",
    }));
    scheda.append(intestazione);

    const dati = crea("dl", { classe: "sessione-scheda__dati" });
    dati.append(creaDato("Data", formatoData.format(inizio)));
    dati.append(creaDato("Orario", `${formatoOra.format(inizio)} – ${formatoOra.format(fine)}`));
    dati.append(creaDato("Durata", `${formattaNumero(durataMinuti)} min`));
    dati.append(creaDato(
        "Posti disponibili",
        `${formattaNumero(sessione.postiDisponibili)} su ${formattaNumero(sessione.capienza)}`
    ));
    scheda.append(dati);

    if (sessione.prenotabile && ruoloCorrente() === RUOLI.CLIENTE) {
        const pulsante = crea("button", {
            classe: "pulsante",
            testo: "Prenota",
            attributi: { type: "button" },
        });
        pulsante.addEventListener("click", () => prenota(sessione, pulsante));
        scheda.append(pulsante);
    }

    return scheda;
}

async function prenota(sessione, pulsante) {
    pulisciMessaggi();
    pulsante.disabled = true;
    let testo;
    let tipo;
    try {
        await richiesta("booking", `/sessioni/${sessione.sessioneId}/prenotazioni`, {
            metodo: "POST",
            autenticata: true,
        });
        const inizio = new Date(sessione.dataOraInizio);
        testo = `Prenotazione confermata: ${sessione.nomeTracciato}, `
            + `${formatoData.format(inizio)} alle ${formatoOra.format(inizio)}.`;
        tipo = "successo";
    } catch (errore) {
        if (errore.stato === 401) {
            mostraErrore("Accesso richiesto", errore.message, true);
            return;
        }
        testo = errore.message;
        tipo = "errore";
    }
    // Anche dopo un rifiuto i posti possono essere cambiati: si aggiorna l'elenco.
    await caricaSessioni();
    pulsante.disabled = false;
    if (!sezioneSessioni.hidden) {
        mostraMessaggio(testo, tipo);
        document.getElementById("messaggi").scrollIntoView({ block: "center" });
    }
}

function mostraSessioni(sessioni) {
    const elenco = document.getElementById("elenco-sessioni");
    const avvisoVuoto = document.getElementById("sessioni-vuoto");
    elenco.replaceChildren(...sessioni.map(creaSchedaSessione));
    avvisoVuoto.hidden = sessioni.length > 0;
    sezioneCaricamento.hidden = true;
    sezioneErrore.hidden = true;
    sezioneSessioni.hidden = false;
}

async function caricaTracciatiFiltro() {
    try {
        const tracciati = await richiesta("booking", "/tracciati");
        if (!Array.isArray(tracciati)) {
            return;
        }
        const opzioni = [crea("option", { testo: "Tutti i tracciati", attributi: { value: "" } })];
        for (const t of tracciati) {
            if (t && Number.isSafeInteger(t.tracciatoId) && typeof t.nome === "string") {
                opzioni.push(crea("option", {
                    testo: t.nome,
                    attributi: { value: String(t.tracciatoId) },
                }));
            }
        }
        filtroTracciato.replaceChildren(...opzioni);
    } catch {
        // Il filtro per tracciato resta comunque utilizzabile con l'opzione predefinita.
    }
}

function costruisciPercorso() {
    const parametri = new URLSearchParams();
    if (filtroTracciato.value) {
        parametri.set("tracciatoId", filtroTracciato.value);
    }
    if (filtroDa.value) {
        parametri.set("da", new Date(filtroDa.value).toISOString());
    }
    if (filtroA.value) {
        parametri.set("a", new Date(filtroA.value).toISOString());
    }
    const query = parametri.toString();
    return query ? `/sessioni?${query}` : "/sessioni";
}

async function caricaSessioni() {
    if (ruoloCorrente() === RUOLI.VISITATORE) {
        mostraErrore(
            "Accesso richiesto",
            "Effettua l'accesso per consultare le sessioni future e verificare i posti disponibili.",
            true
        );
        return;
    }

    pulisciMessaggi();
    if (filtroDa.value && filtroA.value && new Date(filtroA.value) < new Date(filtroDa.value)) {
        mostraMessaggio("La data di fine intervallo non può precedere la data di inizio.", "errore");
        return;
    }

    pulsanteFiltra.disabled = true;
    try {
        const sessioni = await richiesta("booking", costruisciPercorso(), { autenticata: true });
        if (!Array.isArray(sessioni) || !sessioni.every(sessioneValida)) {
            mostraErrore("Dati non disponibili", "Il servizio ha inviato dati incompleti. Riprova più tardi.");
            return;
        }
        mostraSessioni(sessioni);
    } catch (errore) {
        if (errore.stato === 401) {
            mostraErrore("Accesso richiesto", errore.message, true);
        } else if (sezioneSessioni.hidden) {
            mostraErrore("Impossibile caricare le sessioni", errore.message);
        } else {
            mostraMessaggio(errore.message, "errore");
        }
    } finally {
        pulsanteFiltra.disabled = false;
    }
}

moduloFiltri.addEventListener("submit", (evento) => {
    evento.preventDefault();
    caricaSessioni();
});

pulsanteAzzera.addEventListener("click", () => {
    moduloFiltri.reset();
    caricaSessioni();
});

document.addEventListener(EVENTO_SESSIONE, () => {
    if (ruoloCorrente() === RUOLI.VISITATORE) {
        caricaSessioni();
    }
});

inizializzaPagina();
if (ruoloCorrente() !== RUOLI.VISITATORE) {
    caricaTracciatiFiltro();
}
caricaSessioni();
