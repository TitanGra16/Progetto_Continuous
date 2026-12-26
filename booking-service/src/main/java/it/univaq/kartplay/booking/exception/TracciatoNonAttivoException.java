package it.univaq.kartplay.booking.exception;

/** Il tracciato è disattivato e non può più essere modificato. */
public class TracciatoNonAttivoException extends RuntimeException {

    public TracciatoNonAttivoException() {
        super("Il tracciato è disattivato e non può essere modificato.");
    }
}
