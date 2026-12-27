package it.univaq.kartplay.booking.dto;

import java.time.LocalDateTime;

public record SessioneElencoResponse(
        Long sessioneId,
        Long tracciatoId,
        String nomeTracciato,
        LocalDateTime dataOraInizio,
        LocalDateTime dataOraFine,
        int capienza,
        long postiOccupati,
        long postiDisponibili,
        boolean prenotabile) {
}
