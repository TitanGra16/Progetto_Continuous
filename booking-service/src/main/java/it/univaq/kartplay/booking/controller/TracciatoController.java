package it.univaq.kartplay.booking.controller;

import it.univaq.kartplay.booking.dto.TracciatoRequest;
import it.univaq.kartplay.booking.dto.TracciatoResponse;
import it.univaq.kartplay.booking.service.TracciatoService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Endpoint REST dei tracciati, sotto {@code /api/v1/tracciati}. I permessi sono in SecurityConfig. */
@RestController
@RequestMapping("/api/v1/tracciati")
public class TracciatoController {

    private final TracciatoService tracciatoService;

    public TracciatoController(TracciatoService tracciatoService) {
        this.tracciatoService = tracciatoService;
    }

    /** Elenco dei tracciati attivi, consultabile anche senza login (UE-01). */
    @GetMapping
    public List<TracciatoResponse> elenco() {
        return tracciatoService.elencoAttivi();
    }

    /** Dettaglio di un tracciato, consultabile anche senza login (UE-02). */
    @GetMapping("/{tracciatoId}")
    public TracciatoResponse dettaglio(@PathVariable Long tracciatoId, HttpServletRequest richiesta) {
        return tracciatoService.dettaglio(tracciatoId, richiesta.isUserInRole("GESTORE"));
    }

    /** Crea un tracciato (UE-03, solo gestore). */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TracciatoResponse crea(@RequestBody TracciatoRequest dati) {
        return tracciatoService.crea(dati);
    }

    /** Modifica uno o più campi di un tracciato (UE-03, solo gestore). */
    @PatchMapping("/{tracciatoId}")
    public TracciatoResponse modifica(@PathVariable Long tracciatoId, @RequestBody TracciatoRequest dati) {
        return tracciatoService.modifica(tracciatoId, dati);
    }

    /** Disattiva un tracciato senza cancellarlo (UE-03, solo gestore). */
    @DeleteMapping("/{tracciatoId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void disattiva(@PathVariable Long tracciatoId) {
        tracciatoService.disattiva(tracciatoId);
    }
}
