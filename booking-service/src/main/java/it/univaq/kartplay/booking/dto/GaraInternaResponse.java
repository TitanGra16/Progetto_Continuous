package it.univaq.kartplay.booking.dto;

import java.time.Instant;

public record GaraInternaResponse(long garaId, String nome, long tracciatoId, String nomeTracciato,
        boolean tracciatoAttivo, Instant dataOraInizio, Instant dataOraFine, int capienzaMassima) {
}
