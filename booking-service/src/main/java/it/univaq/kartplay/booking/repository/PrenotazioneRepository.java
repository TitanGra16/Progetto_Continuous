package it.univaq.kartplay.booking.repository;

import it.univaq.kartplay.booking.datamodel.Prenotazione;
import java.time.LocalDateTime;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

/** Accesso alle prenotazioni salvate in {@code booking_db}. */
public interface PrenotazioneRepository extends JpaRepository<Prenotazione, Long> {

    Optional<Prenotazione> findBySessioneIdAndUtenteId(Long sessioneId, Long utenteId);

    long countBySessioneIdAndStato(Long sessioneId, Prenotazione.Stato stato);

    /** Verifica se il cliente ha già una prenotazione confermata che cade nell'intervallo. */
    @Query("""
            SELECT COUNT(p) > 0 FROM Prenotazione p
            JOIN Sessione s ON s.id = p.sessioneId
            JOIN OccupazioneTracciato o ON o.occupazioneId = s.occupazioneId
            WHERE p.utenteId = :utenteId
              AND p.stato = CONFERMATA
              AND o.dataOraInizio < :fine AND o.dataOraFine > :inizio
            """)
    boolean esisteConfermataNellIntervallo(Long utenteId, LocalDateTime inizio, LocalDateTime fine);
}
