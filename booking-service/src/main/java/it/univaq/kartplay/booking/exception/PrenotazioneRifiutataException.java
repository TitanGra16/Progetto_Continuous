package it.univaq.kartplay.booking.exception;

/** Una regola di dominio impedisce la prenotazione (409, codici in docs/api.md). */
public class PrenotazioneRifiutataException extends RuntimeException {

    private final String codice;

    public PrenotazioneRifiutataException(String codice, String messaggio) {
        super(messaggio);
        this.codice = codice;
    }

    public String getCodice() {
        return codice;
    }
}
