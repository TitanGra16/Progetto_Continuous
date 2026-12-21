package it.univaq.kartplay.user.exception;

/**
 * Eccezione sollevata quando si tenta di registrare un account con un indirizzo email
 * già presente nel sistema (corrisponde a HTTP {@code 409 Conflict} con codice
 * {@code EMAIL_GIA_REGISTRATA}).
 */
public class EmailGiaRegistrataException extends RuntimeException {

    /**
     * Crea l'eccezione con il messaggio predefinito {@code "Email già registrata"}.
     */
    public EmailGiaRegistrataException() {
        super("Email già registrata");
    }
}
