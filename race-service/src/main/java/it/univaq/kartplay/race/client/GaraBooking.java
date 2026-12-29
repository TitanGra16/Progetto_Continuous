package it.univaq.kartplay.race.client;

import java.time.Instant;

public record GaraBooking(long garaId, String nome, long tracciatoId, String nomeTracciato,
        boolean tracciatoAttivo, Instant dataOraInizio, Instant dataOraFine, int capienzaMassima) {

    boolean valida() {
        return garaId > 0 && tracciatoId > 0 && capienzaMassima > 0
                && nome != null && !nome.isBlank()
                && nomeTracciato != null && !nomeTracciato.isBlank()
                && dataOraInizio != null && dataOraFine != null && dataOraInizio.isBefore(dataOraFine);
    }
}
