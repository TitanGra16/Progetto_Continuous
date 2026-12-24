package it.univaq.kartplay.booking.exception;

/** Sessioni o gare non ancora concluse impediscono l'operazione sul tracciato. */
public class TracciatoConAttivitaFutureException extends RuntimeException {

    public TracciatoConAttivitaFutureException(String messaggio) {
        super(messaggio);
    }
}
