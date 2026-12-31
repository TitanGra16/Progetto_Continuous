package it.univaq.kartplay.race.controller;

import it.univaq.kartplay.race.dto.ErroreResponse;
import it.univaq.kartplay.race.service.PartecipantiService;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class PartecipantiController {
    private final PartecipantiService servizio;

    public PartecipantiController(PartecipantiService servizio) {
        this.servizio = servizio;
    }

    @GetMapping("/api/v1/gare/{garaId}/iscrizioni")
    public ResponseEntity<?> elenco(@PathVariable long garaId) {
        var risposta = servizio.elenco(garaId);
        if (risposta.isEmpty()) {
            return ResponseEntity.status(404).body(
                    new ErroreResponse("GARA_NON_TROVATA", "Gara non trovata.", List.of()));
        }
        return ResponseEntity.ok(risposta.get());
    }
}
