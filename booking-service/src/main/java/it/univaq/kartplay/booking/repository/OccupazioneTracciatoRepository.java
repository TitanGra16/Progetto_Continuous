package it.univaq.kartplay.booking.repository;

import it.univaq.kartplay.booking.datamodel.OccupazioneTracciato;
import java.time.LocalDateTime;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OccupazioneTracciatoRepository extends JpaRepository<OccupazioneTracciato, Long> {

    /** Verifica se un'attività sullo stesso tracciato interseca l'intervallo richiesto. */
    @Query(value = """
            SELECT EXISTS (
                SELECT 1
                FROM occupazione_tracciato
                WHERE tracciato_id = :tracciatoId
                  AND data_ora_inizio < :dataOraFine
                  AND data_ora_fine > :dataOraInizio
            )
            """, nativeQuery = true)

    boolean esisteSovrapposizione(
            @Param("tracciatoId") Long tracciatoId,
            @Param("dataOraInizio") LocalDateTime dataOraInizio,
            @Param("dataOraFine") LocalDateTime dataOraFine);
}