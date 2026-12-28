package it.univaq.kartplay.booking.validation;

import it.univaq.kartplay.booking.dto.GaraRequest;

public class GaraValidator {
    
    private GaraValidator() {}

    public static GaraRequest validaCreazione(GaraRequest dati) {

        if (dati == null) {
            throw new IllegalArgumentException("I dati della gara sono obbligatori.");
        } 
        if (dati.nome() == null || dati.nome().isBlank()) {
            throw new IllegalArgumentException("Il nome della gara è obbligatorio.");
        }

        if (dati.nome().length() > 150) {
            throw new IllegalArgumentException("Il nome della gara non può superare i 150 caratteri.");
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
