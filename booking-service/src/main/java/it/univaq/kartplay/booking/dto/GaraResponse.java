package it.univaq.kartplay.booking.dto;

import java.time.Instant;
import java.time.ZoneOffset;

import it.univaq.kartplay.booking.datamodel.Gara;
import it.univaq.kartplay.booking.datamodel.OccupazioneTracciato;

public record GaraResponse(
        Long garaId,
        Long tracciatoId,
        String nome,
        Instant dataOraInizio,
        Instant dataOraFine,
        int capienza) {

    public static GaraResponse da(Gara gara, OccupazioneTracciato occupazione) {
        return new GaraResponse(
                gara.getId(),
                occupazione.getTracciatoId(),
                gara.getNome(),
                occupazione.getDataOraInizio().toInstant(ZoneOffset.UTC),
                occupazione.getDataOraFine().toInstant(ZoneOffset.UTC),
                occupazione.getCapienzaRichiesta());
    }
}
