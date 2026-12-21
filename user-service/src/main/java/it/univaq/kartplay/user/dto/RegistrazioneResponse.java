package it.univaq.kartplay.user.dto;

/**
 * Payload della risposta restituita con stato {@code 201 Created} da
 * {@code POST /api/v1/autenticazione/registrazione}.
 *
 * @param utenteId identificativo univoco assegnato al nuovo utente
 * @param nome nome dell'utente registrato
 * @param cognome cognome dell'utente registrato
 * @param email indirizzo email dell'utente registrato
 * @param ruolo ruolo assegnato all'account (per la registrazione pubblica, {@code CLIENTE})
 */
public record RegistrazioneResponse(
    Long utenteId,
    String nome,
    String cognome,
    String email,
    String ruolo
) {}