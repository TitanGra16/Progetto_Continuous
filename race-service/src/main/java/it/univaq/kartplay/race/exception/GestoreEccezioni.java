package it.univaq.kartplay.race.exception;

import it.univaq.kartplay.race.dto.ErroreResponse;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice
public class GestoreEccezioni {
    @ExceptionHandler(NonAutenticatoException.class)
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    public ErroreResponse accesso() {
        return new ErroreResponse("NON_AUTENTICATO", "Accedi per continuare.", List.of());
    }

    @ExceptionHandler(AccessDeniedException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public ErroreResponse permessi() {
        return new ErroreResponse("NON_AUTORIZZATO", "Accesso non consentito.", List.of());
    }

    @ExceptionHandler(ServizioNonDisponibileException.class)
    @ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
    public ErroreResponse servizio(ServizioNonDisponibileException errore) {
        return new ErroreResponse("SERVIZIO_DIPENDENTE_NON_DISPONIBILE", errore.getMessage(), List.of());
    }

    @ExceptionHandler(RisultatoException.class)
    public ResponseEntity<ErroreResponse> erroreRisultato(RisultatoException errore) {
        return ResponseEntity.status(errore.getStato())
                .body(new ErroreResponse(errore.getCodice(), errore.getMessage(), List.of()));
    }

    @ExceptionHandler(GaraNonTrovataException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ErroreResponse garaNonTrovata(GaraNonTrovataException errore) {
        return new ErroreResponse("RISORSA_NON_TROVATA", errore.getMessage(), List.of());
    }

    @ExceptionHandler(IscrizioneRifiutataException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ErroreResponse iscrizioneRifiutata(IscrizioneRifiutataException errore) {
        return new ErroreResponse(errore.getCodice(), errore.getMessage(), List.of());
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErroreResponse corpoNonValido() {
        return new ErroreResponse("RICHIESTA_NON_VALIDA", "I dati inviati non sono validi.", List.of());
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErroreResponse parametroNonValido() {
        return new ErroreResponse("RICHIESTA_NON_VALIDA", "Controlla i parametri della richiesta.", List.of());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErroreResponse richiestaNonValida(IllegalArgumentException errore) {
        String messaggio = errore.getMessage() != null && !errore.getMessage().isBlank()
                ? errore.getMessage()
                : "Richiesta non valida.";
        return new ErroreResponse("RICHIESTA_NON_VALIDA", messaggio, List.of());
    }
}
