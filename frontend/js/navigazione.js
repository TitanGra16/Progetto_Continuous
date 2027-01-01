// Voci del menu principale e ruoli a cui vengono mostrate (RNF-10).
//
// Il filtro per ruolo riguarda SOLO la presentazione: nascondere una voce non
// protegge nulla, perché ogni permesso è verificato dal backend.
//
// `pagina: null` indica una funzionalità non ancora realizzata: la voce compare
// come "in arrivo" e non è un collegamento. Chi realizza la user story crea la
// pagina e ne inserisce qui il nome del file.

import { RUOLI } from "./sessione.js";

const TUTTI = [RUOLI.VISITATORE, RUOLI.CLIENTE, RUOLI.GESTORE];
const AUTENTICATI = [RUOLI.CLIENTE, RUOLI.GESTORE];

export const VOCI_NAVIGAZIONE = Object.freeze([
    { etichetta: "Home", pagina: "index.html", ruoli: TUTTI },
    { etichetta: "Tracciati", pagina: "tracciati.html", ruoli: TUTTI, userStory: "UE-01" },
    { etichetta: "Sessioni", pagina: "sessioni.html", ruoli: AUTENTICATI, userStory: "UE-07" },
    { etichetta: "Le mie prenotazioni", pagina: "prenotazioni.html", ruoli: [RUOLI.CLIENTE], userStory: "UE-09" },
    { etichetta: "Gare", pagina: "gare.html", ruoli: AUTENTICATI, userStory: "UE-13" },
    { etichetta: "Le mie iscrizioni", pagina: "iscrizioni.html", ruoli: [RUOLI.CLIENTE], userStory: "UE-17" },
    { etichetta: "Storico tempi", pagina: null, ruoli: AUTENTICATI, userStory: "UE-21" },
    { etichetta: "Gestione tracciati", pagina: "gestione-tracciati.html", ruoli: [RUOLI.GESTORE], userStory: "UE-03" },
    { etichetta: "Gestione gare", pagina: "gestione-gare.html", ruoli: [RUOLI.GESTORE], userStory: "UE-12" },
    { etichetta: "Partecipanti", pagina: "partecipanti.html", ruoli: [RUOLI.GESTORE], userStory: "UE-15" },
    { etichetta: "Gestione sessioni", pagina: "gestione-sessioni.html", ruoli: [RUOLI.GESTORE], userStory: "UE-06" },
    { etichetta: "Registrati", pagina: "registrazione.html", ruoli: [RUOLI.VISITATORE], userStory: "UE-04" },
    { etichetta: "Accedi", pagina: "accesso.html", ruoli: [RUOLI.VISITATORE], userStory: "UE-05" },
    { etichetta: "Esci", azione: "uscita", ruoli: AUTENTICATI, userStory: "UE-05" },
]);

/** Voci da mostrare al ruolo indicato. */
export function vociPerRuolo(ruolo) {
    return VOCI_NAVIGAZIONE.filter((voce) => voce.ruoli.includes(ruolo));
}
