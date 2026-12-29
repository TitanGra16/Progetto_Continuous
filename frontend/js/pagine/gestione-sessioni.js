import { richiesta } from "../api.js";
import { EVENTO_SESSIONE, RUOLI, ruoloCorrente } from "../sessione.js";
import { crea, inizializzaPagina, mostraMessaggio } from "../ui.js";

const sezioneAccesso = document.getElementById("sezione-accesso");
const sezioneGestione = document.getElementById("sezione-gestione");
const selettoreTracciato = document.getElementById("tracciato");
const campoCapienza = document.getElementById("capienza");
const elencoSessioni = document.getElementById("elenco-sessioni");
const statoElencoSessioni = document.getElementById("stato-elenco-sessioni");
const sessioniVuote = document.getElementById("sessioni-vuote");
const modulo = document.getElementById("modulo-sessione");
const pulsanteInvia = document.getElementById("pulsante-invia");
let tracciatiCaricati = [];

const formatoDataOra = new Intl.DateTimeFormat("it-IT", {
    dateStyle: "medium",
    timeStyle: "short",
});

inizializzaPagina();

function aggiornaSezione() {
    const gestore = ruoloCorrente() === RUOLI.GESTORE;
    sezioneGestione.hidden = !gestore;
    sezioneAccesso.hidden = gestore;
}

aggiornaSezione();
document.addEventListener(EVENTO_SESSIONE, aggiornaSezione);

async function caricaTracciati() {
    try {
        const tracciati = await richiesta("booking", "/tracciati");
        if (!Array.isArray(tracciati)) {
            throw new Error("Il servizio ha restituito un elenco non valido.");
        }

        tracciatiCaricati = tracciati;

        const opzioni = [
            crea("option", {
                testo: "Seleziona un tracciato",
                attributi: { value: "" },
            }),
        ];

        for (const tracciato of tracciatiCaricati) {
            opzioni.push(crea("option", {
                testo: tracciato.nome,
                attributi: { value: String(tracciato.tracciatoId) },
            }));
        }

        selettoreTracciato.replaceChildren(...opzioni);
    } catch (errore) {
        mostraMessaggio(errore.message, "errore");
    }
}

if (ruoloCorrente() === RUOLI.GESTORE) {
    caricaTracciati();
    caricaSessioni();
}

function aggiornaCapienzaMassima() {
    const tracciato = tracciatiCaricati.find(
        (elemento) => String(elemento.tracciatoId) === selettoreTracciato.value,
    );

    if (tracciato === undefined) {
        campoCapienza.removeAttribute("max");
        return;
    }

    campoCapienza.max = String(tracciato.capienzaMassima);
}

selettoreTracciato.addEventListener("change", aggiornaCapienzaMassima);
modulo.addEventListener("submit", inviaSessione);

function sessioneValida(sessione) {
    return sessione !== null
        && typeof sessione === "object"
        && !Array.isArray(sessione)
        && Number.isSafeInteger(sessione.sessioneId)
        && sessione.sessioneId > 0
        && Number.isSafeInteger(sessione.tracciatoId)
        && sessione.tracciatoId > 0
        && typeof sessione.nomeTracciato === "string"
        && sessione.nomeTracciato.length > 0
        && typeof sessione.dataOraInizio === "string"
        && !Number.isNaN(new Date(sessione.dataOraInizio).getTime())
        && typeof sessione.dataOraFine === "string"
        && !Number.isNaN(new Date(sessione.dataOraFine).getTime())
        && Number.isSafeInteger(sessione.capienza)
        && sessione.capienza > 0
        && Number.isSafeInteger(sessione.postiOccupati)
        && sessione.postiOccupati >= 0
        && Number.isSafeInteger(sessione.postiDisponibili)
        && sessione.postiDisponibili >= 0
        && typeof sessione.prenotabile === "boolean";
}

async function caricaPrenotazioni(sessioneId, pannello) {
    pannello.textContent = "Caricamento prenotazioni…";

    try {
        const dati = await richiesta(
            "booking",
            `/sessioni/${sessioneId}/prenotazioni`,
            { autenticata: true },
        );

        if (ruoloCorrente() !== RUOLI.GESTORE) {
            pannello.replaceChildren();
            return;
        }

        pannello.replaceChildren();

        pannello.append(crea("p", {
            testo: `Capienza: ${dati.capienza} · Occupati: ${dati.postiOccupati} · Disponibili: ${dati.postiDisponibili}`,
        }));

        if (dati.prenotazioni.length === 0) {
            pannello.append(crea("p", {
                testo: "Nessuna prenotazione presente.",
            }));
            return;
        }

        const elenco = crea("ul");

        for (const prenotazione of dati.prenotazioni) {
            elenco.append(crea("li", {
                testo: `${prenotazione.nome} ${prenotazione.cognome} — ${prenotazione.stato}`,
            }));
        }

        pannello.append(elenco);
    } catch (errore) {
        pannello.textContent = errore.message;
    }
}

function creaVoceSessione(sessione) {
    const inizio = new Date(sessione.dataOraInizio);
    const fine = new Date(sessione.dataOraFine);
    const durataMinuti = Math.round((fine.getTime() - inizio.getTime()) / 60000);
    const voce = crea("li", { classe: "gestione-riga" });
    const dati = crea("div", { classe: "gestione-riga__dati" });

    dati.append(crea("h3", {
        classe: "gestione-riga__nome",
        testo: sessione.nomeTracciato,
    }));
    dati.append(crea("p", {
        classe: "gestione-riga__misure",
        testo: `${formatoDataOra.format(inizio)} – ${formatoDataOra.format(fine)}`,
    }));
    dati.append(crea("p", {
        classe: "gestione-riga__misure",
        testo: `Durata: ${durataMinuti} minuti · Capienza: ${sessione.capienza} · Occupati: ${sessione.postiOccupati} · Disponibili: ${sessione.postiDisponibili}`,
    }));
    dati.append(crea("p", {
        classe: "gestione-riga__stato",
        testo: sessione.prenotabile ? "Prenotabile" : "Completa",
    }));

    const dettaglio = crea("details");

    dettaglio.append(crea("summary", {
        testo: "Visualizza prenotazioni",
    }));

    const pannello = crea("div", {
        attributi: { "aria-live": "polite" },
    });

    dettaglio.append(pannello);

    dettaglio.addEventListener("toggle", () => {
        if (dettaglio.open) {
            caricaPrenotazioni(sessione.sessioneId, pannello);
        }
    });

    dati.append(dettaglio);
    voce.append(dati);
    return voce;
}

async function caricaSessioni() {
    statoElencoSessioni.hidden = false;
    statoElencoSessioni.textContent = "Caricamento sessioni…";
    sessioniVuote.hidden = true;
    elencoSessioni.replaceChildren();

    try {
        const sessioni = await richiesta("booking", "/sessioni", { autenticata: true });
        if (!Array.isArray(sessioni) || !sessioni.every(sessioneValida)) {
            throw new Error("Il servizio ha restituito un elenco di sessioni non valido.");
        }

        elencoSessioni.replaceChildren(...sessioni.map(creaVoceSessione));
        statoElencoSessioni.hidden = true;
        sessioniVuote.hidden = sessioni.length > 0;
    } catch (errore) {
        statoElencoSessioni.textContent = "Impossibile caricare le sessioni.";
        mostraMessaggio(errore.message, "errore");
    }
}

async function inviaSessione(evento) {
    evento.preventDefault();

    const datiModulo = new FormData(modulo);
    const tracciatoId = Number(datiModulo.get("tracciatoId"));
    const dataOraLocale = datiModulo.get("dataOraInizio");
    const durataMinuti = Number(datiModulo.get("durataMinuti"));
    const capienza = Number(datiModulo.get("capienza"));
    const tracciato = tracciatiCaricati.find((elemento) => elemento.tracciatoId === tracciatoId);
    const dataOra = typeof dataOraLocale === "string" && dataOraLocale !== ""
        ? new Date(dataOraLocale)
        : null;

    if (
        tracciato === undefined
        || dataOra === null
        || Number.isNaN(dataOra.getTime())
        || dataOra.getTime() <= Date.now()
        || !Number.isSafeInteger(durataMinuti)
        || durataMinuti <= 0
        || !Number.isSafeInteger(capienza)
        || capienza <= 0
        || capienza > tracciato.capienzaMassima
    ) {
        mostraMessaggio("Controlla i dati: scegli un tracciato e inserisci un orario futuro, una durata e una capienza valide.", "errore");
        return;
    }

    const dati = {
        tracciatoId,
        // datetime-local usa l'ora locale; il backend si aspetta un LocalDateTime UTC.
        dataOraInizio: dataOra.toISOString(),
        durataMinuti,
        capienza,
    };

    pulsanteInvia.disabled = true;
    try {
        await richiesta("booking", "/sessioni", {
            metodo: "POST",
            corpo: dati,
            autenticata: true,
        });
        mostraMessaggio("Sessione creata.", "successo");
        modulo.reset();
        aggiornaCapienzaMassima();
        await caricaSessioni();
    } catch (errore) {
        mostraMessaggio(errore.message, "errore");
    } finally {
        pulsanteInvia.disabled = false;
    }
}