import { richiesta } from "../api.js";
import { mostraMessaggio } from "../ui.js";

export function pulsanteAnnullamento(prenotazioneId, aggiornaElenco) {
    const pulsante = document.createElement("button");
    pulsante.type = "button";
    pulsante.className = "pulsante pulsante--secondario";
    pulsante.textContent = "Annulla prenotazione";

    pulsante.addEventListener("click", async () => {
        if (pulsante.disabled || !window.confirm("Vuoi annullare la prenotazione e liberare il posto?")) {
            return;
        }

        pulsante.disabled = true;
        try {
            await richiesta("booking", `/prenotazioni/${prenotazioneId}`, {
                metodo: "DELETE",
                autenticata: true
            });
        } catch (errore) {
            pulsante.disabled = [401, 404, 409].includes(errore.stato);
            mostraMessaggio(errore.message, "errore");
            return;
        }

        pulsante.textContent = "Annullata";
        try {
            if (await aggiornaElenco() === false) {
                mostraMessaggio("Prenotazione annullata. Ricarica la pagina per aggiornare l'elenco.", "errore");
                return;
            }
            mostraMessaggio("Prenotazione annullata.", "successo");
        } catch {
            mostraMessaggio("Prenotazione annullata. Ricarica la pagina per aggiornare l'elenco.", "errore");
        }
    });
    return pulsante;
}
