package it.univaq.kartplay.race.controller;

import it.univaq.kartplay.race.dto.ClassificaResponse;
import it.univaq.kartplay.race.service.ClassificaService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ClassificaController {
    private final ClassificaService servizio;

    public ClassificaController(ClassificaService servizio) {
        this.servizio = servizio;
    }

    @GetMapping("/api/v1/gare/{garaId}/classifica")
    public ResponseEntity<ClassificaResponse> classifica(@PathVariable long garaId) {
        ClassificaResponse risposta = servizio.costruisciClassifica(garaId);
        return ResponseEntity.ok(risposta);
    }
}