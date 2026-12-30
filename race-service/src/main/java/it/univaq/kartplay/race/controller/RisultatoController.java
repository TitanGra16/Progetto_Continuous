package it.univaq.kartplay.race.controller;

import it.univaq.kartplay.race.dto.RisultatoRequest;
import it.univaq.kartplay.race.service.RisultatoService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Endpoint REST per l'inserimento e la correzione dei tempi di gara (UE-17, solo gestore). */
@RestController
@RequestMapping("/api/v1/gare")
public class RisultatoController {

    private final RisultatoService servizio;

    public RisultatoController(RisultatoService servizio) {
        this.servizio = servizio;
    }

    /**
     * Registra il miglior tempo di un'iscrizione confermata: 201 al primo inserimento, 200 in caso di correzione.
     *
     * @param garaId identificativo della gara
     * @param iscrizioneId identificativo dell'iscrizione
     * @param richiesta corpo JSON con {@code tempoMiglioreMs}
     * @return risposta vuota con stato 201 o 200
     */
    @PutMapping("/{garaId}/iscrizioni/{iscrizioneId}/risultato")
    public ResponseEntity<Void> registraTempo(
            @PathVariable long garaId,
            @PathVariable long iscrizioneId,
            @RequestBody RisultatoRequest richiesta) {
        boolean creato = servizio.registraTempo(garaId, iscrizioneId, richiesta.tempoMiglioreMs());
        if (creato) {
            return ResponseEntity.status(HttpStatus.CREATED).build();
        }
        return ResponseEntity.ok().build();
    }
}
