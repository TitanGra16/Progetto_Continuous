package it.univaq.kartplay.race.dto;

/**
 * Corpo della richiesta per registrare o correggere il miglior tempo di un partecipante (UE-18).
 *
 * @param tempoMiglioreMs miglior tempo sul giro in millisecondi (intero positivo)
 */
public record RisultatoRequest(
        Long tempoMiglioreMs) {
}
