package it.univaq.kartplay.booking.dto;

import java.time.Instant;

public record GaraRequest(
        String nome,
        Long tracciatoId,
        Instant dataOraInizio,
        Integer durataMinuti,
        Integer capienza) {
}
