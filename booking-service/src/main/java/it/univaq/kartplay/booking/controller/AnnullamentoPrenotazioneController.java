package it.univaq.kartplay.booking.controller;

import it.univaq.kartplay.booking.service.AnnullamentoPrenotazioneService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AnnullamentoPrenotazioneController {

    private final AnnullamentoPrenotazioneService service;

    public AnnullamentoPrenotazioneController(AnnullamentoPrenotazioneService service) {
        this.service = service;
    }

    @DeleteMapping("/api/v1/prenotazioni/{prenotazioneId}")
    public ResponseEntity<Void> annulla(@PathVariable long prenotazioneId,
                                        @AuthenticationPrincipal Long utenteId) {
        service.annulla(prenotazioneId, utenteId);
        return ResponseEntity.noContent().build();
    }
}
