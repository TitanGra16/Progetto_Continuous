package it.univaq.kartplay.booking.exception;

import it.univaq.kartplay.booking.dto.ErroreResponse;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;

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

    @ExceptionHandler(SessioneNonTrovataException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ErroreResponse sessioneNonTrovata(SessioneNonTrovataException e) {
        return new ErroreResponse("RISORSA_NON_TROVATA", e.getMessage(), List.of());
    }

    @ExceptionHandler(PrenotazioneNonTrovataException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ErroreResponse prenotazioneNonTrovata(PrenotazioneNonTrovataException e) {
        return new ErroreResponse("RISORSA_NON_TROVATA", e.getMessage(), List.of());
    }

    @ExceptionHandler(PrenotazioneRifiutataException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ErroreResponse prenotazioneRifiutata(PrenotazioneRifiutataException e) {
        return new ErroreResponse(e.getCodice(), e.getMessage(), List.of());
    }

    /** Corpo mancante o JSON sbagliato, per esempio un testo al posto di un numero. */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErroreResponse corpoNonValido() {
        return new ErroreResponse("RICHIESTA_NON_VALIDA", "I dati inviati non sono validi.", List.of());
    }

    @ExceptionHandler(TracciatoNonAttivoException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ErroreResponse tracciatoNonAttivo(TracciatoNonAttivoException e) {
        return new ErroreResponse("TRACCIATO_NON_ATTIVO", e.getMessage(), List.of());
    }

    @ExceptionHandler(TracciatoConAttivitaFutureException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ErroreResponse tracciatoConAttivitaFuture(TracciatoConAttivitaFutureException e) {
        return new ErroreResponse("TRACCIATO_CON_ATTIVITA_FUTURE", e.getMessage(), List.of());
    }

    @ExceptionHandler(NonAutenticatoException.class)
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    public ErroreResponse nonAutenticato(NonAutenticatoException e) {
        return new ErroreResponse("NON_AUTENTICATO", e.getMessage(), List.of());
    }

    /** Utente riconosciuto ma senza il ruolo richiesto. */
    @ExceptionHandler(AccessDeniedException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public ErroreResponse nonAutorizzato() {
        return new ErroreResponse(
                "NON_AUTORIZZATO", "Non hai i permessi necessari per questa operazione.", List.of());
    }

    @ExceptionHandler(ServizioNonDisponibileException.class)
    @ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
    public ErroreResponse servizioNonDisponibile(ServizioNonDisponibileException e) {
        return new ErroreResponse("SERVIZIO_DIPENDENTE_NON_DISPONIBILE", e.getMessage(), List.of());
    }

    @ExceptionHandler(ResponseStatusException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ErroreResponse conflitto(ResponseStatusException e) {
        String descrizione = e.getReason();
        String codice = descrizione != null && descrizione.contains("sovrappone")
                ? "SOVRAPPOSIZIONE"
                : "CONFLITTO";
        return new ErroreResponse(codice, descrizione, List.of());
    }
}
