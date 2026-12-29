package it.univaq.kartplay.booking.controller;

import it.univaq.kartplay.booking.datamodel.Prenotazione.Stato;
import it.univaq.kartplay.booking.dto.PrenotazioneElencoResponse;
import it.univaq.kartplay.booking.dto.PrenotazioneResponse;
import it.univaq.kartplay.booking.dto.SessionePrenotazioniResponse;
import it.univaq.kartplay.booking.service.PrenotazioneService;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Endpoint REST delle prenotazioni. I permessi sono in SecurityConfig. */
@RestController
@RequestMapping("/api/v1")
public class PrenotazioneController {

    private final PrenotazioneService prenotazioneService;

    public PrenotazioneController(PrenotazioneService prenotazioneService) {
        this.prenotazioneService = prenotazioneService;
    }

    /** Prenota un posto (UE-08, solo cliente): 201 se è nuova, 200 se riattiva quella annullata. */
    @PostMapping("/sessioni/{sessioneId}/prenotazioni")
    public ResponseEntity<PrenotazioneResponse> prenota(
            @PathVariable Long sessioneId, @AuthenticationPrincipal Long utenteId) {
        PrenotazioneService.Esito esito = prenotazioneService.prenota(sessioneId, utenteId);
        return ResponseEntity.status(esito.nuova() ? HttpStatus.CREATED : HttpStatus.OK)
                .body(esito.prenotazione());
    }

    /** Restituisce le prenotazioni del cliente autenticato, con filtro facoltativo sullo stato (UE-09). */
    @GetMapping("/prenotazioni/mie")
    public List<PrenotazioneElencoResponse> consultaPrenotazioni(
            @AuthenticationPrincipal Long utenteId,
            @RequestParam(required = false) Stato stato) {
        return prenotazioneService.consultaPrenotazioni(utenteId, stato);
    }

    /** Restituisce prenotazioni, nominativi e posti residui di una sessione per il gestore (UE-11). */
    @GetMapping("/sessioni/{sessioneId}/prenotazioni")
    public SessionePrenotazioniResponse monitoraPrenotazioni(@PathVariable Long sessioneId) {
        return prenotazioneService.monitoraPrenotazioni(sessioneId);
    }
}
