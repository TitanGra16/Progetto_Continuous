package it.univaq.kartplay.user.controller;

import it.univaq.kartplay.user.dto.VerificaSessioneRequest;
import it.univaq.kartplay.user.dto.VerificaSessioneResponse;
import it.univaq.kartplay.user.exception.ServizioNonAutenticatoException;
import it.univaq.kartplay.user.service.AutenticazioneService;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Controller REST per le API interne di autenticazione sotto {@code /api/v1/interno/autenticazione},
 * riservate a Booking Service e Race Service tramite l'intestazione {@code X-Credenziale-Servizio}.
 */
@RestController
@RequestMapping("/api/v1/interno/autenticazione")
public class AutenticazioneInternaController {

    private final AutenticazioneService autenticazioneService;
    private final String bookingKey;
    private final String raceKey;

    /**
     * Crea il controller interno con il servizio di autenticazione e le chiavi tecniche
     * configurate per Booking Service e Race Service.
     *
     * @param autenticazioneService servizio applicativo di verifica sessione
     * @param bookingKey credenziale tecnica autorizzata per Booking Service
     * @param raceKey credenziale tecnica autorizzata per Race Service
     */
    public AutenticazioneInternaController(
            AutenticazioneService autenticazioneService,
            @Value("${kartplay.internal.booking-key:}") String bookingKey,
            @Value("${kartplay.internal.race-key:}") String raceKey) {
        this.autenticazioneService = autenticazioneService;
        this.bookingKey = bookingKey;
        this.raceKey = raceKey;
    }

    /**
     * Verifica la validità del token opaco di un utente su richiesta di Booking o Race Service.
     *
     * @param chiave credenziale tecnica nell'intestazione {@code X-Credenziale-Servizio}
     * @param richiesta corpo JSON contenente la credenziale opaca dell'utente
     * @return identificativo utente, ruolo e scadenza UTC se la sessione è valida (HTTP {@code 200 OK})
     * @throws ServizioNonAutenticatoException se {@code X-Credenziale-Servizio} è assente o non valida
     */
    @PostMapping("/verifica")
    public VerificaSessioneResponse verifica(
            @RequestHeader(value = "X-Credenziale-Servizio", required = false) String chiave,
            @RequestBody(required = false) VerificaSessioneRequest richiesta) {

        if (!chiaveValida(bookingKey, chiave) && !chiaveValida(raceKey, chiave)) {
            throw new ServizioNonAutenticatoException();
        }

        String credenziale = richiesta == null ? null : richiesta.credenziale();
        return autenticazioneService.verificaSessione(credenziale);
    }

    private boolean chiaveValida(String attesa, String ricevuta) {
        return attesa != null
                && !attesa.isBlank()
                && ricevuta != null
                && MessageDigest.isEqual(
                        attesa.getBytes(StandardCharsets.UTF_8),
                        ricevuta.getBytes(StandardCharsets.UTF_8)
                );
    }
}
