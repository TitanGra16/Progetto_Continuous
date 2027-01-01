import { richiesta } from "../api.js";
import { EVENTO_SESSIONE, ruoloCorrente, RUOLI } from "../sessione.js";
import { crea, inizializzaPagina, mostraMessaggio, pulisciMessaggi } from "../ui.js";

const periodo = document.getElementById("periodo");
const filtri = document.getElementById("filtri-gare");
const elenco = document.getElementById("elenco-gare");
const stato = document.getElementById("stato");
const accesso = document.getElementById("accesso");
const riprova = document.getElementById("riprova");

// Ignora le risposte iniziate prima di un cambio di sessione.
let versioneSessione = 0;

const data = new Intl.DateTimeFormat("it-IT", { dateStyle: "medium" });
const ora = new Intl.DateTimeFormat("it-IT", { timeStyle: "short" });

function dato(etichetta, valore) {
    const campo = crea("div", { classe: "sessione-scheda__dato" });
    campo.append(crea("dt", { testo: etichetta }), crea("dd", { testo: valore }));
    return campo;
}

function indicatorePosti(gara) {
    const disponibilita = gara.postiDisponibili + " su " + gara.capienza;
    if (gara.postiDisponibili === 0) {
        return crea("span", {
            classe: "sessione-badge sessione-badge--esaurita",
            testo: "Esaurita · " + disponibilita,
        });
    }
    return crea("span", {
        classe: "sessione-badge sessione-badge--prenotabile",
        testo: "Posti liberi · " + disponibilita,
    });
}

function pulsante(testo, azione) {
    const bottone = crea("button", { classe: "pulsante", testo, attributi: { type: "button" } });
    bottone.addEventListener("click", azione);
    return bottone;
}

async function iscrivi(gara) {
    if (riprova.disabled) return;
    const versione = versioneSessione;
    bloccaControlli();
    stato.textContent = "Iscrizione in corso…";
    pulisciMessaggi();
    let esito;
    let tipo;
    try {
        const risposta = await richiesta("race", `/gare/${gara.garaId}/iscrizioni`, {
            metodo: "POST", autenticata: true,
        });
        if (risposta?.garaId !== gara.garaId || risposta.stato !== "CONFERMATA") {
            throw new Error("Conferma non ricevuta. Controlla lo stato dell'iscrizione.");
        }
        esito = "Iscrizione confermata per " + gara.nome + ".";
        tipo = "successo";
    } catch (errore) {
        esito = errore.message;
        tipo = "errore";
    }
    if (versione !== versioneSessione) return;
    sbloccaControlli();
    // Anche dopo un rifiuto posti e stato possono essere cambiati.
    await caricaGare();
    if (versione !== versioneSessione) return;
    mostraMessaggio(esito, tipo);
    riprova.focus();
}

function tabellaClassifica(nomeGara, righe) {
    const tabella = crea("table", {
        classe: "classifica-gara",
        attributi: { "aria-label": "Classifica " + nomeGara },
    });
    const testa = crea("thead");
    const titoli = crea("tr");
    for (const testo of ["Pos.", "Pilota", "Tempo"]) {
        titoli.append(crea("th", { testo, attributi: { scope: "col" } }));
    }
    testa.append(titoli);
    const corpo = crea("tbody");
    for (const riga of righe) {
        const { posizione, nome, cognome, tempoMiglioreMs } = riga;
        if (!Number.isInteger(posizione) || posizione < 1 || typeof nome !== "string"
            || typeof cognome !== "string" || !Number.isInteger(tempoMiglioreMs) || tempoMiglioreMs < 1) {
            throw new Error("Classifica non disponibile. Riprova più tardi.");
        }
        const tempo = (tempoMiglioreMs / 1000).toFixed(3).replace(".", ",");
        const tr = crea("tr");
        tr.append(crea("td", { testo: posizione + "°" }),
            crea("td", { testo: nome + " " + cognome }),
            crea("td", { testo: tempo + " s" }));
        corpo.append(tr);
    }
    tabella.append(testa, corpo);
    return tabella;
}

async function mostraClassifica(gara, area, bottone) {
    bottone.disabled = true;
    area.textContent = "Caricamento classifica…";
    try {
        const righe = await richiesta("race", `/gare/${gara.garaId}/classifica`, { autenticata: true });
        if (!Array.isArray(righe) || righe.some(riga => riga == null)) {
            throw new Error("Classifica non disponibile. Riprova più tardi.");
        }
        if (righe.length) area.replaceChildren(tabellaClassifica(gara.nome, righe));
        else area.textContent = "Nessun tempo disponibile.";
        bottone.textContent = "Aggiorna classifica";
    } catch (errore) {
        area.textContent = errore.message;
    }
    bottone.disabled = false;
}

function schedaGara(gara, iscrizioni) {
    const scheda = crea("article", { classe: "sessione-scheda" });
    const titolo = crea("div", { classe: "sessione-scheda__intestazione" });
    titolo.append(crea("h2", { classe: "sessione-scheda__tracciato", testo: gara.nome }));
    if (periodo.value === "FUTURA") titolo.append(indicatorePosti(gara));
    const inizio = new Date(gara.dataOraInizio);
    const dati = crea("dl", { classe: "sessione-scheda__dati" });
    dati.append(dato("Tracciato", gara.nomeTracciato),
        dato("Data", data.format(inizio)), dato("Orario", ora.format(inizio)));
    scheda.append(titolo, dati);
    if (periodo.value === "CONCLUSA") {
        const area = crea("div", { attributi: { "aria-live": "polite" } });
        const apri = pulsante("Mostra classifica", () => mostraClassifica(gara, area, apri));
        scheda.append(apri, area);
    } else if (iscrizioni) {
        const statoIscrizione = iscrizioni.get(gara.garaId);
        if (statoIscrizione) {
            const testo = statoIscrizione === "CONFERMATA" ? "Iscrizione confermata" : "Iscrizione annullata";
            const classe = statoIscrizione === "CONFERMATA" ? "gara-confermata" : "gara-annullata";
            scheda.append(crea("p", { testo, classe }));
        }
        if (statoIscrizione !== "CONFERMATA" && gara.postiDisponibili > 0) {
            scheda.append(pulsante(statoIscrizione ? "Iscriviti di nuovo" : "Iscriviti", () => iscrivi(gara)));
        }
    }
    return scheda;
}

function garaValida(gara) {
    return Number.isSafeInteger(gara?.garaId) && gara.garaId > 0
        && typeof gara.nome === "string" && gara.nome.trim() !== ""
        && typeof gara.nomeTracciato === "string" && gara.nomeTracciato.trim() !== ""
        && typeof gara.dataOraInizio === "string" && !Number.isNaN(Date.parse(gara.dataOraInizio))
        && Number.isInteger(gara.capienza) && gara.capienza > 0
        && Number.isInteger(gara.postiDisponibili)
        && gara.postiDisponibili >= 0 && gara.postiDisponibili <= gara.capienza;
}

/** Stato dell'iscrizione del cliente per ogni gara: garaId -> CONFERMATA o ANNULLATA. */
async function iscrizioniCliente() {
    const mie = await richiesta("race", "/iscrizioni/mie", { autenticata: true });
    if (!Array.isArray(mie)) throw new Error("Iscrizioni non valide");
    const stati = new Map();
    for (const iscrizione of mie) {
        const statoValido = iscrizione?.stato === "CONFERMATA" || iscrizione?.stato === "ANNULLATA";
        if (!statoValido || !Number.isSafeInteger(iscrizione.garaId)
            || iscrizione.garaId <= 0 || stati.has(iscrizione.garaId)) {
            throw new Error("Iscrizioni non valide");
        }
        stati.set(iscrizione.garaId, iscrizione.stato);
    }
    return stati;
}

function richiediAccesso() {
    elenco.replaceChildren();
    pulisciMessaggi();
    stato.textContent = "Accedi per consultare le gare.";
    filtri.hidden = true;
    accesso.hidden = false;
    riprova.hidden = true;
}

async function caricaGare() {
    if (riprova.disabled) return;
    const versione = versioneSessione;
    pulisciMessaggi();
    elenco.replaceChildren();
    if (ruoloCorrente() === RUOLI.VISITATORE) {
        richiediAccesso();
        return;
    }
    accesso.hidden = true;
    filtri.hidden = false;
    bloccaControlli();
    stato.textContent = "Caricamento delle gare…";
    try {
        const concluse = periodo.value === "CONCLUSA";
        const percorso = concluse ? "/gare?periodo=CONCLUSA" : "/gare";
        const gare = await richiesta("race", percorso, { autenticata: true });
        if (versione !== versioneSessione) return;
        if (!Array.isArray(gare) || !gare.every(garaValida)) {
            throw new Error("Dati delle gare non validi");
        }
        gare.sort((a, b) => Date.parse(a.dataOraInizio) - Date.parse(b.dataOraInizio));
        const visibili = concluse
            ? gare.filter(gara => gara.risultatiPubblicati === true).reverse()
            : gare;
        let iscrizioni;
        let erroreIscrizioni;
        const cliente = ruoloCorrente() === RUOLI.CLIENTE;
        if (!concluse && cliente && visibili.length) {
            try {
                iscrizioni = await iscrizioniCliente();
            } catch (errore) {
                erroreIscrizioni = errore.stato === 403
                    ? "Non hai i permessi per consultare le tue iscrizioni."
                    : "Stato iscrizioni non disponibile. Aggiorna le gare per riprovare.";
            }
        }
        if (versione !== versioneSessione) return;
        elenco.replaceChildren(...visibili.map(gara => schedaGara(gara, iscrizioni)));
        const vuoto = concluse ? "Nessuna gara con risultati pubblicati." : "Non ci sono gare in programma.";
        stato.textContent = erroreIscrizioni ?? (visibili.length ? "" : vuoto);
        riprova.textContent = "Aggiorna gare";
        riprova.hidden = false;
    } catch (errore) {
        if (versione !== versioneSessione) return;
        stato.textContent = errore.stato === 403
            ? "Non hai i permessi per consultare le gare."
            : "Impossibile caricare le gare. Riprova tra poco.";
        riprova.textContent = "Riprova";
        riprova.hidden = false;
    }
    sbloccaControlli();
}

function bloccaControlli() {
    elenco.setAttribute("inert", "");
    periodo.disabled = true;
    riprova.disabled = true;
}

function sbloccaControlli() {
    elenco.removeAttribute("inert");
    periodo.disabled = false;
    riprova.disabled = false;
}

inizializzaPagina();
// api.js chiude la sessione quando un servizio risponde 401: anche quel caso arriva qui.
document.addEventListener(EVENTO_SESSIONE, () => {
    versioneSessione++;
    sbloccaControlli();
    if (ruoloCorrente() === RUOLI.VISITATORE) {
        richiediAccesso();
        accesso.focus();
    } else {
        caricaGare();
    }
});

async function aggiornaGare(evento) {
    const controllo = evento.currentTarget;
    await caricaGare();
    // Il controllo era disabilitato durante il caricamento e ha perso il focus.
    controllo.focus();
}

periodo.addEventListener("change", aggiornaGare);
riprova.addEventListener("click", aggiornaGare);

// Tornando indietro il browser può ripristinare una pagina con posti ormai occupati.
window.addEventListener("pageshow", evento => {
    if (evento.persisted) caricaGare();
});
caricaGare();
