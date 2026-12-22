package it.univaq.kartplay.user.exception;

import it.univaq.kartplay.user.dto.ErroreResponse;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Gestore centralizzato delle eccezioni REST dello User Service.
 *
 * <p>Converte le eccezioni di validazione, deserializzazione e conflitto di dominio
 * nel formato uniforme {@link ErroreResponse} definito in {@code docs/api.md}.
 */
@RestControllerAdvice
public class GestoreEccezioni {

    /**
     * Gestisce errori di validazione dei dati in ingresso restituendo {@code 400 Bad Request}.
     *
     * @param e eccezione di argomento non valido
     * @return risposta di errore con codice {@code RICHIESTA_NON_VALIDA}
     */
    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErroreResponse richiestaNonValida(IllegalArgumentException e) {
        return new ErroreResponse(
                "RICHIESTA_NON_VALIDA",
                e.getMessage(),
                List.of()
        );
    }

    /**
     * Gestisce il tentativo di registrazione con un'email già presente restituendo {@code 409 Conflict}.
     *
     * @param e eccezione di email già registrata
     * @return risposta di errore con codice {@code EMAIL_GIA_REGISTRATA}
     */
    @ExceptionHandler(EmailGiaRegistrataException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ErroreResponse emailGiaRegistrata(EmailGiaRegistrataException e) {
        return new ErroreResponse(
                "EMAIL_GIA_REGISTRATA",
                e.getMessage(),
                List.of()
        );
    }

    /**
     * Gestisce il tentativo di accesso con credenziali errate restituendo {@code 401 Unauthorized}.
     *
     * @param e eccezione di credenziali non valide
     * @return risposta di errore con codice {@code NON_AUTENTICATO}
     */
    @ExceptionHandler(CredenzialiNonValideException.class)
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    public ErroreResponse credenzialiNonValide(CredenzialiNonValideException e) {
        return new ErroreResponse(
                "NON_AUTENTICATO",
                e.getMessage(),
                List.of()
        );
    }

    /**
     * Gestisce l'assenza o l'invalidità della credenziale tecnica di servizio restituendo
     * {@code 401 Unauthorized}.
     *
     * @param e eccezione di servizio non autenticato
     * @return risposta di errore con codice {@code SERVIZIO_NON_AUTENTICATO}
     */
    @ExceptionHandler(ServizioNonAutenticatoException.class)
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    public ErroreResponse servizioNonAutenticato(ServizioNonAutenticatoException e) {
        return new ErroreResponse(
                "SERVIZIO_NON_AUTENTICATO",
                e.getMessage(),
                List.of()
        );
    }

    /**
     * Gestisce un corpo JSON mancante o malformato restituendo {@code 400 Bad Request}.
     *
     * @return risposta di errore generica con codice {@code RICHIESTA_NON_VALIDA}
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErroreResponse corpoNonValido() {
        return new ErroreResponse(
                "RICHIESTA_NON_VALIDA",
                "Dati della richiesta non validi",
                List.of()
        );
    }
}
