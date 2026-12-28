package it.univaq.kartplay.booking.controller;

import it.univaq.kartplay.booking.dto.GaraElencoResponse;
import it.univaq.kartplay.booking.dto.GaraRequest;
import it.univaq.kartplay.booking.dto.GaraResponse;
import it.univaq.kartplay.booking.service.GaraService;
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

/** Endpoint REST delle gare sotto {@code /api/v1/gare}. */
@RestController
@RequestMapping("/api/v1/gare")
public class GaraController {

    private final GaraService garaService;

    public GaraController(GaraService garaService) {
        this.garaService = garaService;
    }

    /** Restituisce le gare.*/
    @GetMapping
    public List<GaraElencoResponse> elenco() {
        return garaService.elencoGare();
    }

    /** Crea una nuova gara(solo gestore). */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public GaraResponse crea(@RequestBody GaraRequest dati) {
        return garaService.crea(dati);
    }
}