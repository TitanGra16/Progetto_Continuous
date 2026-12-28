package it.univaq.kartplay.booking.repository;

import it.univaq.kartplay.booking.dto.GaraInternaResponse;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class ProgrammaGareRepository {
    private final JdbcTemplate jdbc;

    public ProgrammaGareRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    // Race usa lo stesso elenco anche per lo storico dei tracciati disattivati.
    public List<GaraInternaResponse> elenco(Long tracciatoId, Instant da, Instant a) {
        StringBuilder sql = new StringBuilder("""
                SELECT g.gara_id, g.nome, t.tracciato_id, t.nome AS nome_tracciato, t.attivo,
                       o.data_ora_inizio, o.data_ora_fine, o.capienza_richiesta
                FROM gara g
                JOIN occupazione_tracciato o ON o.occupazione_id = g.occupazione_id
                JOIN tracciato t ON t.tracciato_id = o.tracciato_id
                WHERE o.tipo_occupazione = 'GARA'
                """);
        List<Object> parametri = new ArrayList<>();
        if (tracciatoId != null) {
            sql.append(" AND t.tracciato_id = ?");
            parametri.add(tracciatoId);
        }
        if (da != null) {
            sql.append(" AND o.data_ora_inizio >= ?");
            parametri.add(LocalDateTime.ofInstant(da, ZoneOffset.UTC));
        }
        if (a != null) {
            sql.append(" AND o.data_ora_inizio <= ?");
            parametri.add(LocalDateTime.ofInstant(a, ZoneOffset.UTC));
        }
        sql.append(" ORDER BY o.data_ora_inizio, g.gara_id");
        return jdbc.query(sql.toString(), (r, indice) -> new GaraInternaResponse(
                r.getLong("gara_id"), r.getString("nome"), r.getLong("tracciato_id"),
                r.getString("nome_tracciato"), r.getBoolean("attivo"),
                r.getObject("data_ora_inizio", LocalDateTime.class).toInstant(ZoneOffset.UTC),
                r.getObject("data_ora_fine", LocalDateTime.class).toInstant(ZoneOffset.UTC),
                r.getInt("capienza_richiesta")), parametri.toArray());
    }
}
