package it.univaq.kartplay.user.dto;

/**
 * Dati pubblici restituiti per un utente, senza informazioni riservate.
 *
 * @param utenteId identificativo univoco dell'utente
 * @param nome nome dell'utente
 * @param cognome cognome dell'utente
 */
public record UtenteNomeResponse(
    Long utenteId,
    String nome,
    String cognome
) {}
