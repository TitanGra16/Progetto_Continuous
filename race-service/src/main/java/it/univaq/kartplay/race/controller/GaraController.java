package it.univaq.kartplay.race.controller;

import it.univaq.kartplay.race.dto.GaraResponse;
import it.univaq.kartplay.race.dto.IscrizioneResponse;
import it.univaq.kartplay.race.service.GaraService;
import it.univaq.kartplay.race.service.GaraService.Periodo;
import java.time.Instant;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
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

    /** Iscrive il cliente autenticato a una gara disponibile. */
    @PostMapping("/api/v1/gare/{garaId}/iscrizioni")
    public ResponseEntity<IscrizioneResponse> iscrivi(
            @PathVariable long garaId,
            @AuthenticationPrincipal Long utenteId) {

        var esito = servizio.iscrivi(garaId, utenteId);

        IscrizioneResponse risposta = new IscrizioneResponse(
                esito.iscrizioneId(),
                garaId,
                "CONFERMATA"
        );

        if (esito.nuova()) {
            return ResponseEntity.status(HttpStatus.CREATED).body(risposta);
        }

        return ResponseEntity.ok(risposta);
    }
}
