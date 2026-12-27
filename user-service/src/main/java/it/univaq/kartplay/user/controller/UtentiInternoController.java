package it.univaq.kartplay.user.controller;

import it.univaq.kartplay.user.datamodel.Utente;
import it.univaq.kartplay.user.dto.UtenteNomeResponse;
import it.univaq.kartplay.user.dto.UtentiIdRequest;
import it.univaq.kartplay.user.exception.ServizioNonAutenticatoException;
import it.univaq.kartplay.user.repository.UtenteRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Controller REST per le API interne degli utenti, riservate a Booking Service
 * e Race Service tramite l'intestazione {@code X-Credenziale-Servizio}.
 */
@RestController
@RequestMapping("/api/v1/interno/utenti")
public class UtentiInternoController {

    private final UtenteRepository utenteRepository;
    private final String bookingKey;
    private final String raceKey;

    /**
     * Crea il controller con il repository e le chiavi tecniche dei servizi interni.
     *
     * @param utenteRepository repository degli utenti
     * @param bookingKey credenziale tecnica autorizzata per Booking Service
     * @param raceKey credenziale tecnica autorizzata per Race Service
     */
    public UtentiInternoController(
            UtenteRepository utenteRepository,
            @Value("${kartplay.internal.booking-key:}") String bookingKey,
            @Value("${kartplay.internal.race-key:}") String raceKey) {
        this.utenteRepository = utenteRepository;
        this.bookingKey = bookingKey;
        this.raceKey = raceKey;
    }

    /**
     * Restituisce i nomi pubblici degli utenti identificati nella richiesta.
     *
     * @param chiave credenziale tecnica nell'intestazione {@code X-Credenziale-Servizio}
     * @param richiesta identificativi degli utenti da cercare
     * @return utenti trovati con il solo identificativo, nome e cognome
     * @throws ServizioNonAutenticatoException se la credenziale tecnica è assente o non valida
     * @throws IllegalArgumentException se la lista degli identificativi è assente o contiene null
     */
    @PostMapping("/nomi-pubblici")
    public List<UtenteNomeResponse> nomiPubblici(
            @RequestHeader(value = "X-Credenziale-Servizio", required = false) String chiave,
            @RequestBody(required = false) UtentiIdRequest richiesta) {

        if (!chiaveValida(bookingKey, chiave) && !chiaveValida(raceKey, chiave)) {
            throw new ServizioNonAutenticatoException();
        }
        if (richiesta == null || richiesta.utentiId() == null) {
            throw new IllegalArgumentException("La lista utentiId è obbligatoria");
        }
        if (richiesta.utentiId().stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException("La lista utentiId non può contenere valori null");
        }
        if (richiesta.utentiId().isEmpty()) {
            return List.of();
        }

        Map<Long, UtenteNomeResponse> rispostePerId = new HashMap<>();
        for (Utente utente : utenteRepository.findAllById(richiesta.utentiId())) {
            rispostePerId.put(
                    utente.getId(),
                    new UtenteNomeResponse(utente.getId(), utente.getNome(), utente.getCognome()));
        }

        return richiesta.utentiId().stream()
                .distinct()
                .map(rispostePerId::get)
                .filter(Objects::nonNull)
                .toList();
    }

    private boolean chiaveValida(String attesa, String ricevuta) {
        return attesa != null
                && !attesa.isBlank()
                && ricevuta != null
                && MessageDigest.isEqual(
                        attesa.getBytes(StandardCharsets.UTF_8),
                        ricevuta.getBytes(StandardCharsets.UTF_8)
                );
    }
}
