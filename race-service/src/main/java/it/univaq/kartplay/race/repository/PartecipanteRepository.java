package it.univaq.kartplay.race.repository;

import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class PartecipanteRepository {
    public record Iscritto(long iscrizioneId, long utenteId, Long tempoMiglioreMs) {}

    private final JdbcTemplate jdbc;

    public PartecipanteRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Iscritto> confermati(long garaId) {
        return jdbc.query("""
                SELECT i.iscrizione_id, i.utente_id, r.tempo_migliore_ms
                FROM iscrizione i
                LEFT JOIN risultato r ON r.iscrizione_id = i.iscrizione_id
                WHERE i.gara_id = ? AND i.stato = 'CONFERMATA'
                ORDER BY i.iscrizione_id
                """, (riga, indice) -> new Iscritto(riga.getLong("iscrizione_id"),
                        riga.getLong("utente_id"), riga.getObject("tempo_migliore_ms", Long.class)), garaId);
    }
}
