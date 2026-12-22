package it.univaq.kartplay.user.controller;

import it.univaq.kartplay.user.dto.AccessoRequest;
import it.univaq.kartplay.user.dto.AccessoResponse;
import it.univaq.kartplay.user.dto.RegistrazioneRequest;
import it.univaq.kartplay.user.dto.RegistrazioneResponse;
import it.univaq.kartplay.user.exception.CredenzialiNonValideException;
import it.univaq.kartplay.user.service.AutenticazioneService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Controller REST che espone gli endpoint di autenticazione e registrazione
 * sotto {@code /api/v1/autenticazione}.
 */
@RestController
@RequestMapping("/api/v1/autenticazione")
public class AutenticazioneController {

    private final AutenticazioneService autenticazioneService;

    /**
     * Crea il controller con il servizio applicativo di autenticazione.
     *
     * @param autenticazioneService servizio che gestisce la logica di registrazione e accesso
     */
    public AutenticazioneController(AutenticazioneService autenticazioneService) {
        this.autenticazioneService = autenticazioneService;
    }

    /**
     * Registra un nuovo account cliente.
     *
     * @param richiesta dati di registrazione ricevuti nel corpo JSON
     * @return riepilogo dell'utente creato (HTTP {@code 201 Created})
     */
    @PostMapping("/registrazione")
    @ResponseStatus(HttpStatus.CREATED)
    public RegistrazioneResponse registra(@RequestBody RegistrazioneRequest richiesta) {
        return autenticazioneService.registra(richiesta);
    }

    /**
     * Autentica un utente e apre una nuova sessione restituendo il token opaco e la scadenza.
     *
     * @param richiesta credenziali di accesso ricevute nel corpo JSON
     * @return dati della sessione aperta (HTTP {@code 200 OK})
     */
    @PostMapping("/accesso")
    public AccessoResponse accedi(@RequestBody AccessoRequest richiesta) {
        return autenticazioneService.accedi(richiesta);
    }

    /**
     * Revoca la sessione corrispondente al token Bearer presentato nell'intestazione
     * {@code Authorization} (HTTP {@code 204 No Content}).
     *
     * @param autorizzazione intestazione {@code Authorization} nel formato {@code Bearer <token>}
     * @throws CredenzialiNonValideException se l'intestazione è assente o il formato del token non è valido
     */
    @PostMapping("/uscita")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void esci(
            @RequestHeader(value = "Authorization", required = false) String autorizzazione) {

        if (autorizzazione == null || !autorizzazione.regionMatches(true, 0, "Bearer ", 0, 7)) {
            throw new CredenzialiNonValideException();
        }

        String token = autorizzazione.substring(7).strip();

        if (!token.matches("[A-Za-z0-9_-]{43}")) {
            throw new CredenzialiNonValideException();
        }

        autenticazioneService.esci(token);
    }
}