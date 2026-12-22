package it.univaq.kartplay.user.dto;

import java.time.Instant;

/**
 * Payload della risposta restituita con stato {@code 200 OK} da
 * {@code POST /api/v1/interno/autenticazione/verifica} quando la sessione è valida.
 *
 * @param utenteId identificativo univoco dell'utente autenticato
 * @param ruolo ruolo applicativo dell'account ({@code CLIENTE} o {@code GESTORE})
 * @param dataScadenza istante UTC di scadenza della sessione
 */
public record VerificaSessioneResponse(
    Long utenteId,
    String ruolo,
    Instant dataScadenza
) {}

