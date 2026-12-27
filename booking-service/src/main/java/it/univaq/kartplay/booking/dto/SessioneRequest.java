package it.univaq.kartplay.booking.dto;

import java.time.LocalDateTime;

public record SessioneRequest(
    Long tracciatoId,
    LocalDateTime dataOraInizio,
    Integer durataMinuti, 
    Integer capienza
) {}
