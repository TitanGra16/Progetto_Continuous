import { richiesta } from "../api.js";
import { EVENTO_SESSIONE, RUOLI, ruoloCorrente } from "../sessione.js";
import { crea, inizializzaPagina, mostraMessaggio } from "../ui.js";

const sezioneAccesso = document.getElementById("sezione-accesso");
const sezioneGestione = document.getElementById("sezione-gestione");
const selettoreTracciato = document.getElementById("tracciato");
const campoCapienza = document.getElementById("capienza");
const elencoGare = document.getElementById("elenco-gare");
const statoElencoGare = document.getElementById("stato-elenco-gare");
const gareVuote = document.getElementById("gare-vuote");
const modulo = document.getElementById("modulo-gara");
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
    caricaGare();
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
modulo.addEventListener("submit", inviaGara);

function garaValida(gara) {
    return gara !== null
        && typeof gara === "object"
        && !Array.isArray(gara)
        && Number.isSafeInteger(gara.garaId)
        && gara.garaId > 0
        && Number.isSafeInteger(gara.tracciatoId)
        && gara.tracciatoId > 0
        && typeof gara.nomeTracciato === "string"
        && gara.nomeTracciato.length > 0
        && typeof gara.dataOraInizio === "string"
        && !Number.isNaN(new Date(gara.dataOraInizio).getTime())
        && typeof gara.dataOraFine === "string"
        && !Number.isNaN(new Date(gara.dataOraFine).getTime())
        && Number.isSafeInteger(gara.capienza)
        && gara.capienza > 0
}

function creaVoceGara(gara) {
    const inizio = new Date(gara.dataOraInizio);
    const fine = new Date(gara.dataOraFine);
    const durataMinuti = Math.round((fine.getTime() - inizio.getTime()) / 60000);
    const voce = crea("li", { classe: "gestione-riga" });
    const dati = crea("div", { classe: "gestione-riga__dati" });

    dati.append(crea("h3", {
        classe: "gestione-riga__nome",
        testo: gara.nome,
    }));
    dati.append(crea("p", {
        classe: "gestione-riga__tracciato",
        testo: gara.nomeTracciato,
    }));
    dati.append(crea("p", {
        classe: "gestione-riga__misure",
        testo: `${formatoDataOra.format(inizio)} – ${formatoDataOra.format(fine)}`,
    }));
    dati.append(crea("p", {
        classe: "gestione-riga__misure",
        testo: `Durata: ${durataMinuti} minuti · Capienza: ${gara.capienza}`,
    }));
    dati.append(crea("p", {
        classe: "gestione-riga__stato",
    }));
    voce.append(dati);
    return voce;
}

async function caricaGare() {
    statoElencoGare.hidden = false;
    statoElencoGare.textContent = "Caricamento gare…";
    gareVuote.hidden = true;
    elencoGare.replaceChildren();

    try {
        const gare = await richiesta("booking", "/gare", { autenticata: true });
        if (!Array.isArray(gare) || !gare.every(garaValida)) {
            throw new Error("Il servizio ha restituito un elenco di gare non valido.");
        }

        elencoGare.replaceChildren(...gare.map(creaVoceGara));
        statoElencoGare.hidden = true;
        gareVuote.hidden = gare.length > 0;
    } catch (errore) {
        statoElencoGare.textContent = "Impossibile caricare le gare.";
        mostraMessaggio(errore.message, "errore");
    }
}

async function inviaGara(evento) {
    evento.preventDefault();

    const datiModulo = new FormData(modulo);
    const tracciatoId = Number(datiModulo.get("tracciatoId"));
    const nome = datiModulo.get("nome");
    const dataOraLocale = datiModulo.get("dataOraInizio");
    const durataMinuti = Number(datiModulo.get("durataMinuti"));
    const capienza = Number(datiModulo.get("capienza"));
    const tracciato = tracciatiCaricati.find((elemento) => elemento.tracciatoId === tracciatoId);
    const dataOra = typeof dataOraLocale === "string" && dataOraLocale !== ""
        ? new Date(dataOraLocale)
        : null;

    if (
        tracciato === undefined
        || nome === null
        || nome.trim() === ""
        || dataOra === null
        || Number.isNaN(dataOra.getTime())
        || dataOra.getTime() <= Date.now()
        || !Number.isSafeInteger(durataMinuti)
        || durataMinuti <= 0
        || !Number.isSafeInteger(capienza)
        || capienza <= 0
        || capienza > tracciato.capienzaMassima
    ) {
        mostraMessaggio("Controlla i dati: scegli un tracciato e inserisci un nome valido, un orario futuro, una durata e una capienza valide.", "errore");
        return;
    }

    const dati = {
        tracciatoId,
        nome,
        // datetime-local usa l'ora locale; il backend si aspetta un LocalDateTime UTC.
        dataOraInizio: dataOra.toISOString(),
        durataMinuti,
        capienza,
    };

    pulsanteInvia.disabled = true;
    try {
        await richiesta("booking", "/gare", {
            metodo: "POST",
            corpo: dati,
            autenticata: true,
        });
        mostraMessaggio("Gara creata.", "successo");
        modulo.reset();
        aggiornaCapienzaMassima();
        await caricaGare();
    } catch (errore) {
        mostraMessaggio(errore.message, "errore");
    } finally {
        pulsanteInvia.disabled = false;
    }
}