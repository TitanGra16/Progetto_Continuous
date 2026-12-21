package it.univaq.kartplay.user.dto;

import java.util.List;

/**
 * Payload JSON uniforme restituito in caso di errore dalle API REST di Kart Play
 * (secondo {@code docs/api.md}).
 *
 * @param codice codice applicativo dell'errore (es. {@code RICHIESTA_NON_VALIDA}, {@code EMAIL_GIA_REGISTRATA})
 * @param messaggio descrizione leggibile dell'errore da mostrare all'utente
 * @param dettagli elenco di eventuali dettagli aggiuntivi sugli errori rilevati
 */
public record ErroreResponse(
    String codice,
    String messaggio,
    List<String> dettagli
) {}
