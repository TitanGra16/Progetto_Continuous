package it.univaq.kartplay.booking.repository;

import it.univaq.kartplay.booking.datamodel.Tracciato;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

/** Accesso ai tracciati salvati in {@code booking_db}. */
public interface TracciatoRepository extends JpaRepository<Tracciato, Long> {

    /** Restituisce i soli tracciati attivi, ordinati per nome. */
    List<Tracciato> findAllByAttivoTrueOrderByNomeAsc();

    /**
     * Legge il tracciato e ne blocca la riga fino alla fine della transazione, così
     * nessuno può programmare una sessione o una gara nel frattempo (docs/api.md).
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT t FROM Tracciato t WHERE t.id = :id")
    Optional<Tracciato> trovaPerModifica(Long id);

    /**
     * Cerca la prima attività non ancora finita che richiede più posti di quelli indicati.
     *
     * @param id identificativo del tracciato
     * @param posti posti disponibili; con 0 trova qualsiasi attività
     * @return {@code SESSIONE} o {@code GARA}, vuoto se non ce ne sono
     */
    @Query(nativeQuery = true, value = """
            SELECT tipo_occupazione FROM occupazione_tracciato
            WHERE tracciato_id = :id
              AND data_ora_fine > UTC_TIMESTAMP(6)
              AND capienza_richiesta > :posti
            ORDER BY data_ora_inizio
            LIMIT 1
            """)
    Optional<String> trovaAttivitaNonConclusa(Long id, int posti);
}
