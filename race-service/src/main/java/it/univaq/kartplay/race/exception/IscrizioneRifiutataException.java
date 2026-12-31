package it.univaq.kartplay.race.exception;

/** Una regola di dominio impedisce l'iscrizione. */
public class IscrizioneRifiutataException extends RuntimeException {
    private final String codice;

    public IscrizioneRifiutataException(String codice, String messaggio) {
        super(messaggio);
        this.codice = codice;
    }

    public String getCodice() {
        return codice;
    }
}
