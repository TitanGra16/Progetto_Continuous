package it.univaq.kartplay.booking.repository;

import it.univaq.kartplay.booking.datamodel.Sessione;
import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

/** Accesso alle sessioni salvate in {@code booking_db}. */
public interface SessioneRepository extends JpaRepository<Sessione, Long> {

    /** Sessioni di qualsiasi tracciato che si svolgono, anche in parte, nell'intervallo. */
    @Query("""
            SELECT s.id FROM Sessione s
            JOIN OccupazioneTracciato o ON o.occupazioneId = s.occupazioneId
            WHERE o.dataOraInizio < :fine AND o.dataOraFine > :inizio
            """)
    List<Long> trovaIdNellIntervallo(LocalDateTime inizio, LocalDateTime fine);

    /**
     * Blocca le sessioni fino alla fine della transazione. L'ordine per id è sempre
     * lo stesso, così due richieste non restano in attesa l'una dell'altra.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM Sessione s WHERE s.id IN :ids ORDER BY s.id")
    List<Sessione> bloccaInOrdine(List<Long> ids);
}
