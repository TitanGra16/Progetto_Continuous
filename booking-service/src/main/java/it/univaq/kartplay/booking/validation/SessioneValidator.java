package it.univaq.kartplay.booking.validation;

import it.univaq.kartplay.booking.dto.SessioneRequest;

public class SessioneValidator {
    
    private SessioneValidator() {}

    public static SessioneRequest validaCreazione(SessioneRequest dati) {

        if (dati == null) {
            throw new IllegalArgumentException("I dati della sessione sono obbligatori.");
        } 

        if (dati.tracciatoId() == null || dati.tracciatoId() <= 0 ||
            dati.dataOraInizio() == null || 
            dati.durataMinuti() == null || dati.durataMinuti() <= 0 ||
            dati.capienza() == null || dati.capienza() <= 0) {
            throw new IllegalArgumentException("Id del tracciato, data di inizio, durata e capienza sono obbligatori, e i valori devono essere maggiori di 0.");
        }
        return dati;
    }
}
