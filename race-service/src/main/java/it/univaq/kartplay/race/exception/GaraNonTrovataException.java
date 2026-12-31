package it.univaq.kartplay.race.exception;

/** La gara richiesta non esiste nel programma restituito da Booking. */
public class GaraNonTrovataException extends RuntimeException {
    public GaraNonTrovataException(long garaId) {
        super("La gara " + garaId + " non esiste.");
    }
}
