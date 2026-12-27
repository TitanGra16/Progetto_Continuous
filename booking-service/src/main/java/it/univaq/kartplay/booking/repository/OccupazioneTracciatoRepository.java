package it.univaq.kartplay.booking.repository;

import it.univaq.kartplay.booking.datamodel.OccupazioneTracciato;
import java.time.LocalDateTime;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OccupazioneTracciatoRepository extends JpaRepository<OccupazioneTracciato, Long> {

/** Verifica se un'attività sullo stesso tracciato interseca l'intervallo richiesto. */
@Query("""
    SELECT CASE WHEN COUNT(o) > 0 THEN true ELSE false END
    FROM OccupazioneTracciato o
    WHERE o.tracciatoId = :tracciatoId
      AND o.dataOraInizio < :dataOraFine
      AND o.dataOraFine > :dataOraInizio
    """)
boolean esisteSovrapposizione(
        @Param("tracciatoId") Long tracciatoId,
        @Param("dataOraInizio") LocalDateTime dataOraInizio,
        @Param("dataOraFine") LocalDateTime dataOraFine);
}