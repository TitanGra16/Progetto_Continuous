package it.univaq.kartplay.race.controller;

import it.univaq.kartplay.race.dto.GaraResponse;
import it.univaq.kartplay.race.service.GaraService;
import it.univaq.kartplay.race.service.GaraService.Periodo;
import java.time.Instant;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class GaraController {
    private final GaraService servizio;

    public GaraController(GaraService servizio) {
        this.servizio = servizio;
    }

    @GetMapping("/api/v1/gare")
    public List<GaraResponse> elenco(@RequestParam(defaultValue = "FUTURA") Periodo periodo,
            @RequestParam(required = false) Long tracciatoId,
            @RequestParam(required = false) Instant da,
            @RequestParam(required = false) Instant a) {
        return servizio.elenco(periodo, tracciatoId, da, a);
    }
}
