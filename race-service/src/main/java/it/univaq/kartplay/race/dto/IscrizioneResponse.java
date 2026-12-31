package it.univaq.kartplay.race.dto;

/** Risposta alla richiesta di iscrizione a una gara (UE-14). */
public record IscrizioneResponse(
        long iscrizioneId,
        long garaId,
        String stato
) {
}
