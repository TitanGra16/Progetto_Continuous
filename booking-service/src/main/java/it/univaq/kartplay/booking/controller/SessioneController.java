package it.univaq.kartplay.booking.controller;

import it.univaq.kartplay.booking.dto.SessioneElencoResponse;
import it.univaq.kartplay.booking.dto.SessioneRequest;
import it.univaq.kartplay.booking.dto.SessioneResponse;
import it.univaq.kartplay.booking.service.SessioneService;
import java.time.Instant;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Endpoint REST delle sessioni di guida sotto {@code /api/v1/sessioni}. */
@RestController
@RequestMapping("/api/v1/sessioni")
public class SessioneController {

    private final SessioneService sessioneService;

    public SessioneController(SessioneService sessioneService) {
        this.sessioneService = sessioneService;
    }

    /** Restituisce le sessioni future con filtri facoltativi per tracciato e intervallo UTC. */
    @GetMapping
    public List<SessioneElencoResponse> elenco(
            @RequestParam(required = false) Long tracciatoId,
            @RequestParam(required = false) Instant da,
            @RequestParam(required = false) Instant a) {
        return sessioneService.elencoFuture(tracciatoId, da, a);
    }

    /** Crea una nuova sessione di guida (solo gestore). */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SessioneResponse crea(@RequestBody SessioneRequest dati) {
        return sessioneService.crea(dati);
    }
}