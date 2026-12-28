import { richiesta } from "../api.js";
import { ruoloCorrente, RUOLI } from "../sessione.js";
import { crea, inizializzaPagina } from "../ui.js";

const elenco = document.getElementById("elenco-gare");
const stato = document.getElementById("stato");
const accesso = document.getElementById("accesso");
const riprova = document.getElementById("riprova");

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

function schedaGara(gara) {
    const scheda = crea("article", { classe: "sessione-scheda" });
    const titolo = crea("div", { classe: "sessione-scheda__intestazione" });
    titolo.append(crea("h2", { classe: "sessione-scheda__tracciato", testo: gara.nome }));
    titolo.append(indicatorePosti(gara));
    const inizio = new Date(gara.dataOraInizio);
    const dati = crea("dl", { classe: "sessione-scheda__dati" });
    dati.append(dato("Tracciato", gara.nomeTracciato),
        dato("Data", data.format(inizio)), dato("Orario", ora.format(inizio)));
    scheda.append(titolo, dati);
    return scheda;
}

function garaValida(gara) {
    return typeof gara?.nome === "string" && gara.nome.trim() !== ""
        && typeof gara.nomeTracciato === "string" && gara.nomeTracciato.trim() !== ""
        && typeof gara.dataOraInizio === "string" && !Number.isNaN(Date.parse(gara.dataOraInizio))
        && Number.isInteger(gara.capienza) && gara.capienza > 0
        && Number.isInteger(gara.postiDisponibili)
        && gara.postiDisponibili >= 0 && gara.postiDisponibili <= gara.capienza;
}

function richiediAccesso() {
    stato.textContent = "Accedi per consultare le gare.";
    accesso.hidden = false;
    riprova.hidden = true;
}

async function caricaGare() {
    riprova.disabled = true;
    stato.textContent = "Caricamento delle gare…";
    try {
        const gare = await richiesta("race", "/gare", { autenticata: true });
        if (!Array.isArray(gare) || !gare.every(garaValida)) {
            throw new Error("Dati delle gare non validi");
        }
        gare.sort((a, b) => Date.parse(a.dataOraInizio) - Date.parse(b.dataOraInizio));
        elenco.replaceChildren(...gare.map(schedaGara));
        stato.textContent = gare.length ? "" : "Non ci sono gare in programma.";
        riprova.hidden = true;
    } catch (errore) {
        if (errore.stato === 401) {
            richiediAccesso();
        } else {
            stato.textContent = "Impossibile caricare le gare. Riprova tra poco.";
            riprova.hidden = false;
        }
    } finally {
        riprova.disabled = false;
    }
}

inizializzaPagina();
riprova.addEventListener("click", async () => {
    await caricaGare();
    if (!accesso.hidden) accesso.focus();
    else if (!riprova.hidden) riprova.focus();
    else document.getElementById("titolo").focus();
});
if (ruoloCorrente() === RUOLI.VISITATORE) {
    richiediAccesso();
} else {
    caricaGare();
}
