package it.univaq.kartplay.booking.client;

/**
 * Nome e cognome pubblici di un utente restituiti dallo User Service.
 *
 * @param utenteId identificativo dell'utente
 * @param nome nome dell'utente
 * @param cognome cognome dell'utente
 */
public record UtenteNome(
        Long utenteId,
        String nome,
        String cognome) {
}
