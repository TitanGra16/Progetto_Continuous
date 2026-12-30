package it.univaq.kartplay.race.exception;

import org.springframework.http.HttpStatus;

/** Eccezione di dominio per errori nella registrazione dei risultati di gara (UE-18). */
public class RisultatoException extends RuntimeException {

    private final HttpStatus stato;
    private final String codice;

    /**
     * Crea un'eccezione con codice HTTP, codice applicativo e messaggio descrittivo.
     *
     * @param stato codice di stato HTTP da restituire
     * @param codice codice errore uniforme definito in {@code docs/api.md}
     * @param messaggio descrizione leggibile dell'errore
     */
    public RisultatoException(HttpStatus stato, String codice, String messaggio) {
        super(messaggio);
        this.stato = stato;
        this.codice = codice;
    }

    /** Restituisce lo stato HTTP associato all'errore. */
    public HttpStatus getStato() {
        return stato;
    }

    /** Restituisce il codice errore applicativo. */
    public String getCodice() {
        return codice;
    }
}
