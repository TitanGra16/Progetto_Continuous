// Script della pagina del catalogo dei tracciati attivi (UE-01).
import { richiesta } from "../api.js";
import { crea, formattaNumero, inizializzaPagina } from "../ui.js";

const sezioneCaricamento = document.getElementById("sezione-caricamento");
const sezioneErrore = document.getElementById("sezione-errore");
const sezioneCatalogo = document.getElementById("sezione-catalogo");

function tracciatoValido(tracciato) {
    return tracciato !== null
        && typeof tracciato === "object"
        && !Array.isArray(tracciato)
        && Number.isSafeInteger(tracciato.tracciatoId)
        && tracciato.tracciatoId > 0
        && typeof tracciato.nome === "string"
        && tracciato.nome !== ""
        && typeof tracciato.descrizione === "string"
        && Number.isInteger(tracciato.lunghezzaM)
        && tracciato.lunghezzaM > 0
        && Number.isInteger(tracciato.capienzaMassima)
        && tracciato.capienzaMassima > 0
        && typeof tracciato.attivo === "boolean";
}

function mostraErrore(titolo, testo) {
    document.title = `${titolo} — Kart Play`;
    document.getElementById("titolo-errore").textContent = titolo;
    document.getElementById("testo-errore").textContent = testo;
    sezioneCaricamento.hidden = true;
    sezioneErrore.hidden = false;
}

function creaSchedaTracciato(tracciato) {
    const scheda = crea("article", { classe: "catalogo-scheda" });
    scheda.append(crea("h2", { classe: "catalogo-scheda__nome", testo: tracciato.nome }));
    scheda.append(crea("p", { classe: "catalogo-scheda__descrizione", testo: tracciato.descrizione }));

    const dati = crea("dl", { classe: "catalogo-scheda__dati" });
    const lunghezza = crea("div", { classe: "catalogo-scheda__dato" });
    lunghezza.append(crea("dt", { testo: "Lunghezza" }));
    lunghezza.append(crea("dd", { testo: `${formattaNumero(tracciato.lunghezzaM)} metri` }));
    const capienza = crea("div", { classe: "catalogo-scheda__dato" });
    capienza.append(crea("dt", { testo: "Capienza massima" }));
    capienza.append(crea("dd", { testo: `${formattaNumero(tracciato.capienzaMassima)} piloti` }));
    dati.append(lunghezza, capienza);
    scheda.append(dati);

    const dettaglio = crea("a", {
        classe: "catalogo-scheda__link",
        testo: "Scopri il tracciato",
        attributi: { href: `tracciato.html?id=${tracciato.tracciatoId}` },
    });
    scheda.append(dettaglio);
    return scheda;
}

function mostraCatalogo(tracciati) {
    const tracciatiAttivi = tracciati.filter((tracciato) => tracciato.attivo);
    const elenco = document.getElementById("elenco-tracciati");
    const avvisoVuoto = document.getElementById("catalogo-vuoto");
    elenco.replaceChildren(...tracciatiAttivi.map(creaSchedaTracciato));
    avvisoVuoto.hidden = tracciatiAttivi.length > 0;
    sezioneCaricamento.hidden = true;
    sezioneCatalogo.hidden = false;
}

async function caricaCatalogo() {
    try {
        const tracciati = await richiesta("booking", "/tracciati");
        if (!Array.isArray(tracciati) || !tracciati.every(tracciatoValido)) {
            mostraErrore("Dati non disponibili", "Il servizio ha inviato dati incompleti. Riprova più tardi.");
            return;
        }
        mostraCatalogo(tracciati);
    } catch (errore) {
        mostraErrore("Impossibile caricare i tracciati", errore.message);
    }
}

inizializzaPagina();
caricaCatalogo();
