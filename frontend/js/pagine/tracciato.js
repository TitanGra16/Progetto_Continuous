// Script della pagina di dettaglio di un tracciato (tracciato.html?id=1), UE-02.
import { richiesta } from "../api.js";
import { VOCI_NAVIGAZIONE } from "../navigazione.js";
import { credenzialeCorrente } from "../sessione.js";
import { crea, formattaNumero, inizializzaPagina } from "../ui.js";

const sezioneCaricamento = document.getElementById("sezione-caricamento");
const sezioneErrore = document.getElementById("sezione-errore");
const sezioneDettaglio = document.getElementById("sezione-dettaglio");

/** Legge l'ID dall'indirizzo. Restituisce null se manca o non è un intero positivo. */
function leggiIdTracciato() {
    const parametri = new URLSearchParams(window.location.search);
    const id = Number(parametri.get("id"));
    if (!Number.isSafeInteger(id) || id <= 0) {
        return null;
    }
    return id;
}

/** Controlla che la risposta contenga tutti i dati da mostrare. */
function tracciatoValido(tracciato) {
    return tracciato !== null
        && typeof tracciato.nome === "string"
        && tracciato.nome !== ""
        && typeof tracciato.descrizione === "string"
        && Number.isInteger(tracciato.lunghezzaM)
        && tracciato.lunghezzaM > 0
        && Number.isInteger(tracciato.capienzaMassima)
        && tracciato.capienzaMassima > 0;
}

function mostraErrore(titolo, testo) {
    document.title = `${titolo} — Kart Play`;
    document.getElementById("titolo-errore").textContent = titolo;
    document.getElementById("testo-errore").textContent = testo;
    sezioneCaricamento.hidden = true;
    sezioneErrore.hidden = false;
}

function mostraTracciato(tracciato) {
    document.title = `${tracciato.nome} — Kart Play`;
    document.getElementById("nome-tracciato").textContent = tracciato.nome;
    document.getElementById("descrizione-tracciato").textContent = tracciato.descrizione;
    document.getElementById("lunghezza-tracciato").textContent = formattaNumero(tracciato.lunghezzaM);
    document.getElementById("capienza-tracciato").textContent = formattaNumero(tracciato.capienzaMassima);
    sezioneCaricamento.hidden = true;
    sezioneDettaglio.hidden = false;
}

// Il collegamento compare da solo quando la UE-01 inserisce la pagina del
// catalogo in navigazione.js. Fino ad allora resta il testo "in arrivo".
function mostraCollegamentoCatalogo() {
    for (const voce of VOCI_NAVIGAZIONE) {
        if (voce.userStory === "UE-01" && voce.pagina !== null) {
            const collegamento = crea("a", {
                testo: "Vai al catalogo dei tracciati",
                attributi: { href: voce.pagina },
            });
            document.getElementById("collegamento-catalogo").replaceChildren(collegamento);
        }
    }
}

async function caricaTracciato() {
    const id = leggiIdTracciato();
    if (id === null) {
        mostraErrore("Indirizzo non valido", "L'indirizzo della pagina non indica un tracciato valido.");
        return;
    }

    try {
        // Il gestore vede anche i tracciati disattivati, il visitatore non ha credenziale.
        const autenticata = credenzialeCorrente() !== null;
        const tracciato = await richiesta("booking", `/tracciati/${id}`, { autenticata });
        if (tracciatoValido(tracciato)) {
            mostraTracciato(tracciato);
        } else {
            mostraErrore("Dati non disponibili", "Il servizio ha inviato dati incompleti. Riprova più tardi.");
        }
    } catch (errore) {
        if (errore.stato === 404) {
            // Stesso messaggio per tracciato inesistente o disattivato: il
            // visitatore non deve sapere quale dei due casi si è verificato.
            mostraErrore("Tracciato non trovato", "Il tracciato richiesto non esiste o non è disponibile.");
        } else {
            mostraErrore("Impossibile caricare il tracciato", errore.message);
        }
    }
}

inizializzaPagina();
mostraCollegamentoCatalogo();
caricaTracciato();
