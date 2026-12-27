package it.univaq.kartplay.booking.dto;

import java.time.LocalDateTime;

import it.univaq.kartplay.booking.datamodel.Sessione;
import it.univaq.kartplay.booking.datamodel.OccupazioneTracciato;

public record SessioneResponse(
        Long sessioneId,
        Long tracciatoId,
        LocalDateTime dataOraInizio,
        LocalDateTime dataOraFine,
        int capienza) {

    public static SessioneResponse da(Sessione sessione, OccupazioneTracciato occupazione) {
        return new SessioneResponse(
                sessione.getId(),
                occupazione.getTracciatoId(),
                occupazione.getDataOraInizio(),
                occupazione.getDataOraFine(),
                occupazione.getCapienzaRichiesta());
    }
}
