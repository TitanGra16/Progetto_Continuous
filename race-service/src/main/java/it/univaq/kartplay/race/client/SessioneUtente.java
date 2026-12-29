package it.univaq.kartplay.race.client;

/**
 * Utente riconosciuto dallo User Service.
 *
 * @param utenteId identificativo dell'utente
 * @param ruolo {@code CLIENTE} o {@code GESTORE}
 */
public record SessioneUtente(
    Long utenteId,
    String ruolo
) {}
