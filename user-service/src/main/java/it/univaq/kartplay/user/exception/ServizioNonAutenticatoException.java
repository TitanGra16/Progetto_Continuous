package it.univaq.kartplay.user.exception;

/**
 * Eccezione sollevata quando una chiamata a un endpoint interno {@code /api/v1/interno/**}
 * presenta una credenziale tecnica {@code X-Credenziale-Servizio} assente o non valida
 * (corrisponde a HTTP {@code 401 Unauthorized} con codice {@code SERVIZIO_NON_AUTENTICATO}).
 */
public class ServizioNonAutenticatoException extends RuntimeException {

    /**
     * Crea l'eccezione con il messaggio predefinito {@code "Servizio non autenticato"}.
     */
    public ServizioNonAutenticatoException() {
        super("Servizio non autenticato");
    }
}
