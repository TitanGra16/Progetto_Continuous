package it.univaq.kartplay.booking.controller;

import it.univaq.kartplay.booking.dto.ErroreResponse;
import it.univaq.kartplay.booking.service.AnnullamentoPrenotazioneService;
import java.util.List;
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
    public ResponseEntity<ErroreResponse> annulla(@PathVariable long prenotazioneId,
                                                   @AuthenticationPrincipal Long utenteId) {
        return switch (service.annulla(prenotazioneId, utenteId)) {
            case ANNULLATA -> ResponseEntity.noContent().build();
            case NON_TROVATA -> ResponseEntity.status(404).body(new ErroreResponse(
                    "RISORSA_NON_TROVATA", "Prenotazione non trovata.", List.of()));
            case SESSIONE_INIZIATA -> ResponseEntity.status(409).body(new ErroreResponse(
                    "ATTIVITA_GIA_INIZIATA", "La sessione è già iniziata.", List.of()));
        };
    }
}
