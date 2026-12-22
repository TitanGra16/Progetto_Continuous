package it.univaq.kartplay.user.dto;

/**
 * Payload della richiesta di accesso inviata a
 * {@code POST /api/v1/autenticazione/accesso}.
 *
 * @param email indirizzo email dell'account
 * @param password password in chiaro da verificare rispetto all'hash salvato
 */
public record AccessoRequest(
    String email,
    String password
) {}
