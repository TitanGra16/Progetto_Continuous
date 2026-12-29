package it.univaq.kartplay.booking.exception;

/** La prenotazione non esiste o appartiene a un altro cliente. */
public class PrenotazioneNonTrovataException extends RuntimeException {

    public PrenotazioneNonTrovataException() {
        super("Prenotazione non trovata.");
    }
}
