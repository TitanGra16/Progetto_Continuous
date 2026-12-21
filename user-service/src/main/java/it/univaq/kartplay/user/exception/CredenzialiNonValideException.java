package it.univaq.kartplay.user.exception;

/**
 * Eccezione sollevata quando l'email non corrisponde ad alcun account registrato
 * oppure la password fornita non coincide con l'hash salvato (corrisponde a
 * HTTP {@code 401 Unauthorized} con codice {@code NON_AUTENTICATO}).
 */
public class CredenzialiNonValideException extends RuntimeException {

    /**
     * Crea l'eccezione con il messaggio predefinito {@code "Credenziali non valide"}.
     */
    public CredenzialiNonValideException() {
        super("Credenziali non valide");
    }
}
