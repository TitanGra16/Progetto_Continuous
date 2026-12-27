package it.univaq.kartplay.booking.dto;

import java.time.Instant;
import java.time.ZoneOffset;

import it.univaq.kartplay.booking.datamodel.Sessione;
import it.univaq.kartplay.booking.datamodel.OccupazioneTracciato;

public record SessioneResponse(
        Long sessioneId,
        Long tracciatoId,
        Instant dataOraInizio,
        Instant dataOraFine,
        int capienza) {

    public static SessioneResponse da(Sessione sessione, OccupazioneTracciato occupazione) {
        return new SessioneResponse(
                sessione.getId(),
                occupazione.getTracciatoId(),
                occupazione.getDataOraInizio().toInstant(ZoneOffset.UTC),
                occupazione.getDataOraFine().toInstant(ZoneOffset.UTC),
                occupazione.getCapienzaRichiesta());
    }
}
