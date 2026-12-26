package it.univaq.kartplay.booking.exception;

/** Un altro servizio, necessario per completare la richiesta, non risponde correttamente. */
public class ServizioNonDisponibileException extends RuntimeException {

    public ServizioNonDisponibileException() {
        super("Il servizio è temporaneamente non disponibile. Riprova più tardi.");
    }
}
