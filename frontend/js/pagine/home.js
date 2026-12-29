import { EVENTO_SESSIONE, RUOLI, ruoloCorrente } from "../sessione.js";
import { vociPerRuolo } from "../navigazione.js";
import { crea, inizializzaPagina } from "../ui.js";

function aggiornaSchede() {
    const ruolo = ruoloCorrente();
    document.getElementById("scheda-ospite").hidden = ruolo !== RUOLI.VISITATORE;

    const azioni = document.getElementById("azioni-attivita");
    const scorciatoie = ["UE-07", "UE-09", "UE-13", "UE-03", "UE-12", "UE-06"];
    azioni.replaceChildren();
    for (const voce of vociPerRuolo(ruolo)) {
        if (voce.pagina && scorciatoie.includes(voce.userStory)) {
            azioni.append(crea("a", {
                classe: azioni.childElementCount === 0 ? "pulsante" : "pulsante pulsante--secondario",
                testo: voce.etichetta,
                attributi: { href: voce.pagina }
            }));
        }
    }
    document.getElementById("scheda-attivita").hidden = azioni.childElementCount === 0;
}

inizializzaPagina();
aggiornaSchede();
document.addEventListener(EVENTO_SESSIONE, aggiornaSchede);
