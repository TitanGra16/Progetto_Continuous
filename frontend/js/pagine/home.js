// Script della home (index.html). Ogni pagina ha un proprio modulo in js/pagine/.
import { EVENTO_SESSIONE, RUOLI, ruoloCorrente } from "../sessione.js";
import { inizializzaPagina } from "../ui.js";

function aggiornaSchedaOspite() {
    const scheda = document.getElementById("scheda-ospite");
    if (scheda !== null) {
        scheda.hidden = ruoloCorrente() !== RUOLI.VISITATORE;
    }
}

inizializzaPagina();
aggiornaSchedaOspite();
document.addEventListener(EVENTO_SESSIONE, aggiornaSchedaOspite);
