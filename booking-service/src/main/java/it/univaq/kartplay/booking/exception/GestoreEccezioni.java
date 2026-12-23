package it.univaq.kartplay.booking.exception;

import it.univaq.kartplay.booking.dto.ErroreResponse;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/** Converte le eccezioni del Booking Service nel formato uniforme degli errori (docs/api.md). */
@RestControllerAdvice
public class GestoreEccezioni {

    /** Dati della richiesta fuori dai limiti, per esempio un identificativo negativo. */
    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErroreResponse richiestaNonValida(IllegalArgumentException e) {
        return new ErroreResponse("RICHIESTA_NON_VALIDA", e.getMessage(), List.of());
    }

    /** Parametro del tipo sbagliato, per esempio lettere al posto di un identificativo numerico. */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErroreResponse parametroNonValido(MethodArgumentTypeMismatchException e) {
        return new ErroreResponse(
                "RICHIESTA_NON_VALIDA",
                "Il valore di " + e.getName() + " non è valido.",
                List.of()
        );
    }

    @ExceptionHandler(TracciatoNonTrovatoException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ErroreResponse tracciatoNonTrovato(TracciatoNonTrovatoException e) {
        return new ErroreResponse("RISORSA_NON_TROVATA", e.getMessage(), List.of());
    }
}
