package it.univaq.kartplay.booking.exception;

/** La credenziale dell'utente manca, non è valida o è scaduta. */
public class NonAutenticatoException extends RuntimeException {

    public NonAutenticatoException() {
        super("Accesso richiesto oppure sessione scaduta: si prega di effettuare nuovamente l'accesso.");
    }
}
