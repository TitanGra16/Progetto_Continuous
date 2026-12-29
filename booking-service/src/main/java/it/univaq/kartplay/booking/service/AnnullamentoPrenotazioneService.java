package it.univaq.kartplay.booking.service;

import it.univaq.kartplay.booking.exception.PrenotazioneNonTrovataException;
import it.univaq.kartplay.booking.exception.PrenotazioneRifiutataException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AnnullamentoPrenotazioneService {

    private final JdbcTemplate jdbc;

    public AnnullamentoPrenotazioneService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional
    public void annulla(long prenotazioneId, long utenteId) {
        // Blocchiamo prima la sessione, nello stesso ordine usato per prenotare.
        var sessioni = jdbc.queryForList("""
                SELECT s.sessione_id FROM sessione s
                WHERE s.sessione_id = (
                    SELECT sessione_id FROM prenotazione
                    WHERE prenotazione_id = ? AND utente_id = ?
                ) FOR UPDATE
                """, Long.class, prenotazioneId, utenteId);
        if (sessioni.isEmpty()) {
            throw new PrenotazioneNonTrovataException();
        }

        var stati = jdbc.queryForList("""
                SELECT stato FROM prenotazione
                WHERE prenotazione_id = ? AND utente_id = ? AND sessione_id = ?
                FOR UPDATE
                """, String.class, prenotazioneId, utenteId, sessioni.getFirst());
        if (stati.isEmpty()) {
            throw new PrenotazioneNonTrovataException();
        }
        if ("ANNULLATA".equals(stati.getFirst())) {
            return;
        }

        int modifiche = jdbc.update("""
                UPDATE prenotazione p
                JOIN sessione s ON s.sessione_id = p.sessione_id
                JOIN occupazione_tracciato o ON o.occupazione_id = s.occupazione_id
                SET p.stato = 'ANNULLATA', p.data_modifica = UTC_TIMESTAMP(6)
                WHERE p.prenotazione_id = ? AND p.utente_id = ?
                  AND p.stato = 'CONFERMATA' AND o.data_ora_inizio > UTC_TIMESTAMP(6)
                """, prenotazioneId, utenteId);
        if (modifiche == 0) {
            throw new PrenotazioneRifiutataException(
                    "ATTIVITA_GIA_INIZIATA", "La sessione è già iniziata.");
        }
    }
}
