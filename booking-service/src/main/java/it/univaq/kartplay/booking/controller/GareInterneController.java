package it.univaq.kartplay.booking.controller;

import it.univaq.kartplay.booking.dto.ErroreResponse;
import it.univaq.kartplay.booking.repository.ProgrammaGareRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class GareInterneController {
    private final ProgrammaGareRepository programma;
    private final String chiaveRace;

    public GareInterneController(ProgrammaGareRepository programma,
            @Value("${kartplay.internal.race-key}") String chiaveRace) {
        this.programma = programma;
        this.chiaveRace = chiaveRace;
    }

    @GetMapping("/api/v1/interno/gare")
    public ResponseEntity<?> elenco(
            @RequestHeader(value = "X-Credenziale-Servizio", required = false) String chiave,
            @RequestParam(required = false) Long tracciatoId,
            @RequestParam(required = false) Instant da,
            @RequestParam(required = false) Instant a) {
        if (chiaveRace.isBlank() || chiave == null || !MessageDigest.isEqual(
                chiaveRace.getBytes(StandardCharsets.UTF_8), chiave.getBytes(StandardCharsets.UTF_8))) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(new ErroreResponse(
                    "SERVIZIO_NON_AUTENTICATO", "Credenziale di servizio non valida.", List.of()));
        }
        if ((tracciatoId != null && tracciatoId <= 0) || (da != null && a != null && !da.isBefore(a))) {
            throw new IllegalArgumentException("Controlla i filtri delle gare.");
        }
        return ResponseEntity.ok(programma.elenco(tracciatoId, da, a));
    }
}
