package it.univaq.kartplay.user.dto;

import java.time.Instant;

/**
 * Payload della risposta restituita con stato {@code 200 OK} da
 * {@code POST /api/v1/autenticazione/accesso}.
 *
 * @param utenteId identificativo univoco dell'utente autenticato
 * @param ruolo ruolo applicativo dell'account ({@code CLIENTE} o {@code GESTORE})
 * @param credenzialeAccesso token opaco generato dal server da inviare nell'intestazione {@code Authorization}
 * @param dataScadenza istante UTC di scadenza della sessione (otto ore dopo l'accesso)
 */
public record AccessoResponse(
    Long utenteId,
    String ruolo,
    String credenzialeAccesso,
    Instant dataScadenza
) {}
