// Script della pagina di accesso (accesso.html).
import { richiesta } from "../api.js";
import { apriSessione } from "../sessione.js";
import {
    inizializzaPagina,
    mostraMessaggio,
    pulisciMessaggi
} from "../ui.js";

inizializzaPagina();

const form = document.getElementById("modulo-accesso");
const pulsante = document.getElementById("pulsante-accesso");

form.addEventListener("submit", async (evento) => {
    evento.preventDefault();

    pulisciMessaggi();
    const dati = new FormData(form);
    const email = dati.get("email").trim().toLowerCase();
    const password = dati.get("password");

    if (!email || !password) {
        mostraMessaggio("Inserisci email e password.", "errore");
        return;
    }

    pulsante.disabled = true;
    try {
        const risposta = await richiesta("user", "/autenticazione/accesso", {
            metodo: "POST",
            corpo: { email, password }
        });

        apriSessione(risposta);
        mostraMessaggio("Accesso effettuato con successo!", "successo");
        form.reset();
    } catch (errore) {
        mostraMessaggio(errore.message, "errore");
    } finally {
        pulsante.disabled = false;
    }
});