package it.univaq.kartplay.race.controller;

import it.univaq.kartplay.race.dto.IscrizioneElencoResponse;
import it.univaq.kartplay.race.repository.IscrizioneRepository.StatoIscrizione;
import it.univaq.kartplay.race.service.IscrizioneService;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Endpoint delle iscrizioni del cliente. I permessi sono in SecurityConfig. */
@RestController
public class IscrizioneController {
    private final IscrizioneService servizio;

    public IscrizioneController(IscrizioneService servizio) {
        this.servizio = servizio;
    }

    /** Il cliente è quello della sessione: non può chiedere le iscrizioni di un altro (UE-17). */
    @GetMapping("/api/v1/iscrizioni/mie")
    public List<IscrizioneElencoResponse> consulta(
            @AuthenticationPrincipal Long utenteId,
            @RequestParam(required = false) StatoIscrizione stato) {
        return servizio.consulta(utenteId, stato);
    }
}
