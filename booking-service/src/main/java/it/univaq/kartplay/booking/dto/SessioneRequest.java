package it.univaq.kartplay.booking.dto;

import java.time.Instant;

public record SessioneRequest(
        Long tracciatoId,
        Instant dataOraInizio,
        Integer durataMinuti,
        Integer capienza) {
}
