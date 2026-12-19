import { richiesta } from "../api.js";
import {
    inizializzaPagina,
    mostraMessaggio,
    pulisciMessaggi
} from "../ui.js";

inizializzaPagina();

const form = document.getElementById("modulo-registrazione");
const pulsante = document.getElementById("pulsante-registrazione");

form.addEventListener("submit", async (evento) => {
    evento.preventDefault();
    pulisciMessaggi();

    const dati = new FormData(form);

    if (dati.get("password") !== dati.get("confermaPassword")) {
        mostraMessaggio("Le due password non coincidono.", "errore");
        return;
    }

    const utente = {
        nome: dati.get("nome").trim(),
        cognome: dati.get("cognome").trim(),
        email: dati.get("email").trim().toLowerCase(),
        password: dati.get("password")
    };

    pulsante.disabled = true;
    try {
        await richiesta("user", "/autenticazione/registrazione", {
            metodo: "POST",
            corpo: utente
        });

        mostraMessaggio(
            "Registrazione completata con successo!",
            "successo"
        );

        form.reset();

    } catch (errore) {
        mostraMessaggio(errore.message, "errore");
    } finally {
        pulsante.disabled = false;
    }
});
