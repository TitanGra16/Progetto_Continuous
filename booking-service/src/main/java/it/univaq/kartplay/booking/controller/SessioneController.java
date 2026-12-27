package it.univaq.kartplay.booking.controller;

import it.univaq.kartplay.booking.dto.SessioneElencoResponse;
import it.univaq.kartplay.booking.dto.SessioneRequest;
import it.univaq.kartplay.booking.dto.SessioneResponse;
import it.univaq.kartplay.booking.service.SessioneService;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/sessioni")
public class SessioneController {

    private final SessioneService sessioneService;

    public SessioneController(SessioneService sessioneService) {
        this.sessioneService = sessioneService;
    }

    @GetMapping
    public List<SessioneElencoResponse> elenco() {
        return sessioneService.elencoFuture();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SessioneResponse crea(@RequestBody SessioneRequest dati) {
        return sessioneService.crea(dati);
    }
}