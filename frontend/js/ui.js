// Funzioni comuni di interfaccia (Issue #11).
//
// Regola di sicurezza: il testo proveniente dalle API viene sempre inserito
// con textContent, mai con innerHTML, così non può essere interpretato come
// HTML o script (protezione da XSS).

import { richiesta } from "./api.js";
import { vociPerRuolo } from "./navigazione.js";
import { EVENTO_SESSIONE, chiudiSessione, ruoloCorrente } from "./sessione.js";

const formatoDataOra = new Intl.DateTimeFormat("it-IT", { dateStyle: "medium", timeStyle: "short" });
// "always" mostra il punto anche nei numeri di quattro cifre (1.200).
const formatoNumero = new Intl.NumberFormat("it-IT", { useGrouping: "always" });

/**
 * Crea un elemento con classe, testo e attributi facoltativi.
 *
 * Attenzione: la protezione di textContent vale solo per `testo`. Gli `attributi`
 * vengono impostati così come sono e NON sono resi sicuri automaticamente: non
 * passare mai dati ricevuti dalle API (o inseriti dall'utente) in attributi che
 * il browser interpreta, come gli eventi `on*` (onclick, onerror, ...), `style`,
 * oppure `href`/`src` (che potrebbero contenere un indirizzo "javascript:").
 * Per questi attributi usare solo valori scritti nel codice.
 */
export function crea(tag, { classe, testo, attributi } = {}) {
    const elemento = document.createElement(tag);
    if (classe) {
        elemento.className = classe;
    }
    if (testo !== undefined) {
        elemento.textContent = String(testo);
    }
    for (const [nome, valore] of Object.entries(attributi ?? {})) {
        elemento.setAttribute(nome, valore);
    }
    return elemento;
}

/**
 * Mostra un messaggio nell'area dei messaggi della pagina.
 * @param {string} testo
 * @param {"informazione"|"successo"|"errore"} [tipo]
 */
export function mostraMessaggio(testo, tipo = "informazione") {
    const area = document.getElementById("messaggi");
    if (area === null) {
        return;
    }
    area.replaceChildren(crea("p", { classe: `messaggio messaggio--${tipo}`, testo }));
}

/** Rimuove i messaggi mostrati. */
export function pulisciMessaggi() {
    document.getElementById("messaggi")?.replaceChildren();
}

/** Data e ora ISO 8601 (UTC, come nelle API) mostrate nell'ora locale. */
export function formattaDataOra(iso) {
    const data = new Date(iso);
    return Number.isNaN(data.getTime()) ? "—" : formatoDataOra.format(data);
}

/** Numero con le convenzioni italiane (per esempio 12.500). */
export function formattaNumero(numero) {
    return formatoNumero.format(numero);
}

function paginaAttuale() {
    const nome = window.location.pathname.split("/").pop();
    return nome === "" ? "index.html" : nome;
}

async function eseguiUscita(pulsante) {
    pulisciMessaggi();
    pulsante.disabled = true;
    try {
        await richiesta("user", "/autenticazione/uscita", {
            metodo: "POST",
            autenticata: true,
        });
        chiudiSessione();
        window.location.href = "index.html";
    } catch (errore) {
        mostraMessaggio(errore.message, "errore");
        pulsante.disabled = false;
    }
}

/** Disegna il menu principale in base al ruolo corrente. */
export function mostraNavigazione() {
    const contenitore = document.getElementById("navigazione");
    if (contenitore === null) {
        return;
    }
    const ruolo = ruoloCorrente();
    const elenco = crea("ul", { classe: "menu" });
    for (const voce of vociPerRuolo(ruolo)) {
        const elementoElenco = crea("li");
        if (voce.azione === "uscita") {
            const pulsante = crea("button", {
                classe: "menu__voce menu__azione",
                testo: voce.etichetta,
                attributi: { type: "button" },
            });
            pulsante.addEventListener("click", () => eseguiUscita(pulsante));
            elementoElenco.append(pulsante);
        } else if (voce.pagina === null) {
            // La voce non è un collegamento; "in arrivo" è letto anche dai lettori di schermo.
            const voceInArrivo = crea("span", {
                classe: "menu__voce menu__voce--in-arrivo",
                testo: voce.etichetta,
                attributi: {
                    "data-user-story": voce.userStory,
                    "aria-disabled": "true",
                    title: "Funzionalità in arrivo",
                },
            });
            voceInArrivo.append(crea("span", { classe: "solo-lettori-schermo", testo: " (in arrivo)" }));
            elementoElenco.append(voceInArrivo);
        } else {
            const collegamento = crea("a", {
                classe: "menu__voce",
                testo: voce.etichetta,
                attributi: { href: voce.pagina },
            });
            if (voce.pagina === paginaAttuale()) {
                collegamento.setAttribute("aria-current", "page");
            }
            elementoElenco.append(collegamento);
        }
        elenco.append(elementoElenco);
    }
    contenitore.replaceChildren(elenco);
}

/** Da chiamare all'avvio di ogni pagina: prepara le parti comuni. */
export function inizializzaPagina() {
    mostraNavigazione();
    document.addEventListener(EVENTO_SESSIONE, mostraNavigazione);
}
