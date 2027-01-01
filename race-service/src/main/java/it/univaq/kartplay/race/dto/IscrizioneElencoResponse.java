package it.univaq.kartplay.race.dto;

import it.univaq.kartplay.race.repository.IscrizioneRepository.StatoIscrizione;
import java.time.Instant;

/** Iscrizione del cliente con i dati della gara (UE-17). */
public record IscrizioneElencoResponse(long iscrizioneId, long garaId, String nomeGara,
        long tracciatoId, String nomeTracciato, Instant dataOraInizio, Instant dataOraFine,
        StatoIscrizione stato) {
}
