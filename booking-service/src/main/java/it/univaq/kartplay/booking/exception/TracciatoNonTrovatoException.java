package it.univaq.kartplay.booking.exception;

/** Il tracciato richiesto non esiste oppure non è visibile a chi lo ha richiesto. */
public class TracciatoNonTrovatoException extends RuntimeException {

    public TracciatoNonTrovatoException() {
        super("Il tracciato richiesto non esiste o non è disponibile.");
    }
}
