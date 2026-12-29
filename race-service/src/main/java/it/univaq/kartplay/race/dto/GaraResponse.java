package it.univaq.kartplay.race.dto;

import java.time.Instant;

public record GaraResponse(long garaId, String nome, long tracciatoId, String nomeTracciato,
        Instant dataOraInizio, Instant dataOraFine, int capienza, long postiDisponibili,
        boolean risultatiPubblicati) {
}
