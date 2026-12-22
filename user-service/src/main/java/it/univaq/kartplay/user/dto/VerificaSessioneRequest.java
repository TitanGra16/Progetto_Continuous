package it.univaq.kartplay.user.dto;

/**
 * Payload della richiesta inviata da Booking o Race Service a
 * {@code POST /api/v1/interno/autenticazione/verifica}.
 *
 * @param credenziale token opaco dell'utente da verificare
 */
public record VerificaSessioneRequest(
    String credenziale
) {}
