package it.univaq.kartplay.booking.service;

import it.univaq.kartplay.booking.datamodel.Tracciato;
import it.univaq.kartplay.booking.dto.TracciatoRequest;
import it.univaq.kartplay.booking.dto.TracciatoResponse;
import it.univaq.kartplay.booking.exception.TracciatoConAttivitaFutureException;
import it.univaq.kartplay.booking.exception.TracciatoNonAttivoException;
import it.univaq.kartplay.booking.exception.TracciatoNonTrovatoException;
import it.univaq.kartplay.booking.repository.TracciatoRepository;
import it.univaq.kartplay.booking.validation.TracciatoValidator;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
     * Restituisce i dettagli di un tracciato (UE-02). Solo il gestore vede anche quelli disattivati.
     *
     * @param tracciatoId identificativo del tracciato
     * @param gestore {@code true} se la richiesta arriva dal gestore
     * @return dati del tracciato
     * @throws IllegalArgumentException se l'identificativo non è positivo
     * @throws TracciatoNonTrovatoException se il tracciato non esiste o non è visibile
     */
    public TracciatoResponse dettaglio(Long tracciatoId, boolean gestore) {
        controllaId(tracciatoId);

        Optional<Tracciato> tracciato = tracciatoRepository.findById(tracciatoId);

        // I due casi danno lo stesso errore, così chi chiama non può scoprire
        // l'esistenza di un tracciato disattivato.
        if (tracciato.isEmpty() || (!tracciato.get().isAttivo() && !gestore)) {
            throw new TracciatoNonTrovatoException();
        }
        return TracciatoResponse.da(tracciato.get());
    }

    /**
     * Crea un tracciato, subito attivo.
     *
     * @throws IllegalArgumentException se i dati non sono validi
     */
    @Transactional
    public TracciatoResponse crea(TracciatoRequest richiesta) {
        TracciatoRequest dati = TracciatoValidator.validaCreazione(richiesta);
        Tracciato tracciato = new Tracciato(
                dati.nome(), dati.descrizione(), dati.lunghezzaM(), dati.capienzaMassima());
        return TracciatoResponse.da(tracciatoRepository.save(tracciato));
    }

    /**
     * Modifica i campi indicati di un tracciato attivo.
     *
     * @throws IllegalArgumentException se i dati non sono validi
     * @throws TracciatoNonTrovatoException se il tracciato non esiste
     * @throws TracciatoNonAttivoException se il tracciato è disattivato
     * @throws TracciatoConAttivitaFutureException se la nuova capienza non basta per un'attività programmata
     */
    @Transactional
    public TracciatoResponse modifica(Long tracciatoId, TracciatoRequest richiesta) {
        controllaId(tracciatoId);
        TracciatoRequest dati = TracciatoValidator.validaModifica(richiesta);
        Tracciato tracciato = tracciatoRepository.trovaPerModifica(tracciatoId)
                .orElseThrow(TracciatoNonTrovatoException::new);

        if (!tracciato.isAttivo()) {
            throw new TracciatoNonAttivoException();
        }
        if (dati.capienzaMassima() != null && dati.capienzaMassima() < tracciato.getCapienzaMassima()) {
            rifiutaSeOccupato(tracciatoId, dati.capienzaMassima(), "la nuova capienza non basta.");
        }

        tracciato.modifica(dati.nome(), dati.descrizione(), dati.lunghezzaM(), dati.capienzaMassima());
        return TracciatoResponse.da(tracciato);
    }

    /**
     * Disattiva un tracciato conservandone lo storico.
     * Se è già disattivato non cambia nulla.
     *
     * @throws TracciatoNonTrovatoException se il tracciato non esiste
     * @throws TracciatoConAttivitaFutureException se ci sono sessioni o gare non ancora concluse
     */
    @Transactional
    public void disattiva(Long tracciatoId) {
        controllaId(tracciatoId);
        Tracciato tracciato = tracciatoRepository.trovaPerModifica(tracciatoId)
                .orElseThrow(TracciatoNonTrovatoException::new);

        if (tracciato.isAttivo()) {
            rifiutaSeOccupato(tracciatoId, 0, "non puoi disattivarlo.");
            tracciato.disattiva();
        }
    }

    private void rifiutaSeOccupato(Long tracciatoId, int posti, String motivo) {
        Optional<String> attivita = tracciatoRepository.trovaAttivitaNonConclusa(tracciatoId, posti);
        if (attivita.isPresent()) {
            String nome = attivita.get().equals("GARA") ? "gara" : "sessione";
            throw new TracciatoConAttivitaFutureException(
                    "C'è già una " + nome + " prenotata su questo tracciato: " + motivo);
        }
    }

    private void controllaId(Long tracciatoId) {
        if (tracciatoId <= 0) {
            throw new IllegalArgumentException("L'identificativo del tracciato deve essere un numero positivo.");
        }
    }
}
