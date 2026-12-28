package it.univaq.kartplay.race.repository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class IscrizioneRepository {
    public record Riepilogo(long confermate, boolean risultatiPubblicati) {}

    private final NamedParameterJdbcTemplate jdbc;

    public IscrizioneRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Map<Long, Riepilogo> riepiloghi(List<Long> gare) {
        Map<Long, Riepilogo> risultati = new HashMap<>();
        if (gare.isEmpty()) return risultati;
        String sql = """
                SELECT g.gara_id, COUNT(i.iscrizione_id) AS confermate,
                       g.data_pubblicazione_risultati IS NOT NULL AS pubblicati
                FROM gara_riferimento g
                LEFT JOIN iscrizione i ON i.gara_id = g.gara_id AND i.stato = 'CONFERMATA'
                WHERE g.gara_id IN (:gare)
                GROUP BY g.gara_id, g.data_pubblicazione_risultati
                """;
        jdbc.query(sql, Map.of("gare", gare), riga -> {
            risultati.put(riga.getLong("gara_id"),
                    new Riepilogo(riga.getLong("confermate"), riga.getBoolean("pubblicati")));
        });
        return risultati;
    }
}
