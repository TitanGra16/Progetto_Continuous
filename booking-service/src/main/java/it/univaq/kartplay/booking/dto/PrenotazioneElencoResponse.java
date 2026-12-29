package it.univaq.kartplay.booking.dto;

import it.univaq.kartplay.booking.datamodel.Prenotazione.Stato;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

/**
 * Riepilogo di una prenotazione restituito da {@code GET /api/v1/prenotazioni/mie} (UE-09).
 *
 * @param prenotazioneId identificativo univoco della prenotazione
 * @param sessioneId identificativo della sessione prenotata
 * @param tracciatoId identificativo del tracciato associato alla sessione
 * @param nomeTracciato nome del tracciato
 * @param dataOraInizio istante UTC di inizio della sessione
 * @param dataOraFine istante UTC di fine della sessione
 * @param stato stato attuale della prenotazione ({@code CONFERMATA} o {@code ANNULLATA})
 */
public record PrenotazioneElencoResponse(
        Long prenotazioneId,
        Long sessioneId,
        Long tracciatoId,
        String nomeTracciato,
        Instant dataOraInizio,
        Instant dataOraFine,
        Stato stato) {

    /**
     * Costruttore usato dalla query JPQL per convertire direttamente i timestamp UTC
     * {@link LocalDateTime} in {@link Instant}.
     *
     * @param prenotazioneId identificativo univoco della prenotazione
     * @param sessioneId identificativo della sessione prenotata
     * @param tracciatoId identificativo del tracciato
     * @param nomeTracciato nome del tracciato
     * @param inizio data e ora di inizio in UTC
     * @param fine data e ora di fine in UTC
     * @param stato stato della prenotazione
     */
    public PrenotazioneElencoResponse(
            Long prenotazioneId,
            Long sessioneId,
            Long tracciatoId,
            String nomeTracciato,
            LocalDateTime inizio,
            LocalDateTime fine,
            Stato stato) {

        this(prenotazioneId, sessioneId, tracciatoId,
                nomeTracciato,
                inizio.toInstant(ZoneOffset.UTC),
                fine.toInstant(ZoneOffset.UTC),
                stato);
    }
}
