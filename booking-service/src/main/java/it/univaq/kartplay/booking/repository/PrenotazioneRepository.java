package it.univaq.kartplay.booking.repository;

import it.univaq.kartplay.booking.datamodel.Prenotazione;
import it.univaq.kartplay.booking.dto.PrenotazioneElencoResponse;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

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

    /**
     * Restituisce le prenotazioni del cliente indicato (con filtro facoltativo sullo stato),
     * ordinate dalla sessione più recente alla meno recente.
     *
     * @param utenteId identificativo del cliente autenticato
     * @param stato stato facoltativo da filtrare ({@code null} per includere tutti gli stati)
     * @return elenco delle prenotazioni del cliente
     */
    @Query("""
            SELECT new it.univaq.kartplay.booking.dto.PrenotazioneElencoResponse(
                p.id, s.id, t.id, t.nome,
                o.dataOraInizio, o.dataOraFine, p.stato
            )
            FROM Prenotazione p
            JOIN Sessione s ON s.id = p.sessioneId
            JOIN OccupazioneTracciato o ON o.occupazioneId = s.occupazioneId
            JOIN Tracciato t ON t.id = o.tracciatoId
            WHERE p.utenteId = :utenteId
              AND (:stato IS NULL OR p.stato = :stato)
            ORDER BY o.dataOraInizio DESC
            """)
    List<PrenotazioneElencoResponse> trovaPrenotazioniCliente(
            @Param("utenteId") Long utenteId,
            @Param("stato") Prenotazione.Stato stato);

    /**
     * Restituisce tutte le prenotazioni di una sessione, ordinate per identificativo crescente.
     *
     * @param sessioneId identificativo della sessione
     * @return elenco delle prenotazioni della sessione
     */
    List<Prenotazione> findAllBySessioneIdOrderByIdAsc(Long sessioneId);
}
