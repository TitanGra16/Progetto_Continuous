package it.univaq.kartplay.user.dto;

import java.util.List;

/**
 * Payload della richiesta interna per recuperare i nomi pubblici degli utenti.
 *
 * @param utentiId identificativi degli utenti da cercare
 */
public record UtentiIdRequest(
    List<Long> utentiId
) {}