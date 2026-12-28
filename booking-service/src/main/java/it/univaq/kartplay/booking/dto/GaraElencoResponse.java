package it.univaq.kartplay.booking.dto;

import java.time.Instant;

public record GaraElencoResponse(
        Long garaId,
        Long tracciatoId,
        String nome,
        String nomeTracciato,
        Instant dataOraInizio,
        Instant dataOraFine,
        int capienza,
        long postiOccupati,
        long postiDisponibili,
        boolean prenotabile) {
}