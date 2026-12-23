package it.univaq.kartplay.booking.dto;

import java.util.List;

/**
 * Formato uniforme degli errori delle API REST (docs/api.md).
 *
 * @param codice codice dell'errore, per esempio {@code RISORSA_NON_TROVATA}
 * @param messaggio descrizione leggibile da mostrare all'utente
 * @param dettagli eventuali informazioni aggiuntive
 */
public record ErroreResponse(
    String codice,
    String messaggio,
    List<String> dettagli
) {}
