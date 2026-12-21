package it.univaq.kartplay.user.dto;

/**
 * Payload della richiesta di registrazione utente inviata a
 * {@code POST /api/v1/autenticazione/registrazione}.
 *
 * <p>Il ruolo non fa parte della richiesta perché la registrazione pubblica
 * assegna sempre il ruolo cliente.
 *
 * @param nome nome dell'utente
 * @param cognome cognome dell'utente
 * @param email indirizzo email dell'utente
 * @param password password in chiaro da sottoporre ad hashing prima del salvataggio
 */
public record RegistrazioneRequest(
    String nome,
    String cognome,
    String email,
    String password
) {}
