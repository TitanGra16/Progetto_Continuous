package it.univaq.kartplay.booking.controller;

import it.univaq.kartplay.booking.dto.TracciatoResponse;
import it.univaq.kartplay.booking.service.TracciatoService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Endpoint REST dei tracciati, sotto {@code /api/v1/tracciati}. */
@RestController
@RequestMapping("/api/v1/tracciati")
public class TracciatoController {

    private final TracciatoService tracciatoService;

    public TracciatoController(TracciatoService tracciatoService) {
        this.tracciatoService = tracciatoService;
    }

    /** Dettaglio di un tracciato, consultabile anche senza login (UE-02). */
    @GetMapping("/{tracciatoId}")
    public TracciatoResponse dettaglio(@PathVariable Long tracciatoId) {
        return tracciatoService.dettaglio(tracciatoId);
    }
}
