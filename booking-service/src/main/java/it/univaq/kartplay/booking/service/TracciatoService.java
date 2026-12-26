package it.univaq.kartplay.booking.service;

import it.univaq.kartplay.booking.datamodel.Tracciato;
import it.univaq.kartplay.booking.dto.TracciatoResponse;
import it.univaq.kartplay.booking.exception.TracciatoNonTrovatoException;
import it.univaq.kartplay.booking.repository.TracciatoRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;

/** Regole applicative sui tracciati. */
@Service
public class TracciatoService {

    private final TracciatoRepository tracciatoRepository;

    public TracciatoService(TracciatoRepository tracciatoRepository) {
        this.tracciatoRepository = tracciatoRepository;
    }

    /** Restituisce i tracciati attivi per il catalogo pubblico (UE-01). */
    public List<TracciatoResponse> elencoAttivi() {
        return tracciatoRepository.findAllByAttivoTrueOrderByNomeAsc()
                .stream()
                .map(TracciatoResponse::da)
                .toList();
    }

    /**
     * Restituisce i dettagli di un tracciato attivo (UE-02).
     *
     * @param tracciatoId identificativo del tracciato
     * @return dati del tracciato
     * @throws IllegalArgumentException se l'identificativo non è positivo
     * @throws TracciatoNonTrovatoException se il tracciato non esiste o è disattivato
     */
    public TracciatoResponse dettaglio(Long tracciatoId) {
        if (tracciatoId <= 0) {
            throw new IllegalArgumentException("L'identificativo del tracciato deve essere un numero positivo.");
        }

        Optional<Tracciato> tracciato = tracciatoRepository.findById(tracciatoId);

        // I due casi danno lo stesso errore, così chi chiama non può scoprire
        // l'esistenza di un tracciato disattivato.
        // docs/api.md prevede che il gestore veda anche i tracciati disattivati: la regola
        // verrà aggiunta con il riconoscimento del ruolo nel Booking Service (UE-03).
        if (tracciato.isEmpty() || !tracciato.get().isAttivo()) {
            throw new TracciatoNonTrovatoException();
        }
        return TracciatoResponse.da(tracciato.get());
    }
}
