package it.univaq.kartplay.booking.exception;

/** La sessione richiesta non esiste. */
public class SessioneNonTrovataException extends RuntimeException {

    public SessioneNonTrovataException() {
        super("La sessione richiesta non esiste.");
    }
}
