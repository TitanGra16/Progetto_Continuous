package it.univaq.kartplay.race.repository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

@Repository
public class IscrizioneRepository {
    public record Riepilogo(long confermate, boolean risultatiPubblicati) {}
    public enum StatoIscrizione { CONFERMATA, ANNULLATA }
    public record IscrizioneEsistente(long iscrizioneId, StatoIscrizione stato) {}
    public record IscrizioneCliente(long iscrizioneId, long garaId, StatoIscrizione stato) {}

    private final NamedParameterJdbcTemplate jdbc;

    public IscrizioneRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void creaRiferimentoSeManca(long garaId) {
        String sql = """
                INSERT INTO gara_riferimento (gara_id)
                VALUES (:garaId)
                ON DUPLICATE KEY UPDATE gara_id = gara_id
                """;
        jdbc.update(sql, Map.of("garaId", garaId));
    }

    public void bloccaRiferimento(long garaId) {
        String sql = """
                SELECT gara_id
                FROM gara_riferimento
                WHERE gara_id = :garaId
                FOR UPDATE
                """;
        jdbc.queryForObject(sql, Map.of("garaId", garaId), Long.class);
    }

    public Long contaIscrizioniConfermate(long garaId) {
        String sql = """
                SELECT COUNT(*)
                FROM iscrizione
                WHERE gara_id = :garaId AND stato = 'CONFERMATA'
                """;
        return jdbc.queryForObject(sql, Map.of("garaId", garaId), Long.class);
    }

    public Optional<IscrizioneEsistente> trovaPerGaraEUtente(long garaId, long utenteId) {
        String sql = """
                SELECT iscrizione_id, stato
                FROM iscrizione
                WHERE gara_id = :garaId AND utente_id = :utenteId
                """;
        List<IscrizioneEsistente> trovate = jdbc.query(sql, Map.of(
                "garaId", garaId,
                "utenteId", utenteId), (riga, numero) -> new IscrizioneEsistente(
                        riga.getLong("iscrizione_id"),
                        StatoIscrizione.valueOf(riga.getString("stato"))));
        return trovate.stream().findFirst();
    }

    /** Iscrizioni del cliente, anche annullate; con {@code stato} nullo non applica il filtro. */
    public List<IscrizioneCliente> trovaPerUtente(long utenteId, StatoIscrizione stato) {
        String sql = """
                SELECT iscrizione_id, gara_id, stato
                FROM iscrizione
                WHERE utente_id = :utenteId
                """;
        MapSqlParameterSource parametri = new MapSqlParameterSource("utenteId", utenteId);
        if (stato != null) {
            sql += " AND stato = :stato";
            parametri.addValue("stato", stato.name());
        }
        return jdbc.query(sql, parametri, (riga, numero) -> new IscrizioneCliente(
                riga.getLong("iscrizione_id"),
                riga.getLong("gara_id"),
                StatoIscrizione.valueOf(riga.getString("stato"))));
    }

    public long creaIscrizione(long garaId, long utenteId) {
        String sql = """
                INSERT INTO iscrizione (gara_id, utente_id, stato, data_creazione, data_modifica)
                VALUES (:garaId, :utenteId, 'CONFERMATA', NOW(6), NOW(6))
                """;
        KeyHolder chiave = new GeneratedKeyHolder();
        int inserite = jdbc.update(sql, new MapSqlParameterSource()
                        .addValue("garaId", garaId)
                        .addValue("utenteId", utenteId),
                chiave, new String[]{"iscrizione_id"});
        Number iscrizioneId = chiave.getKey();
        if (inserite != 1 || iscrizioneId == null) {
            throw new IllegalStateException("Impossibile recuperare l'identificativo dell'iscrizione creata.");
        }
        return iscrizioneId.longValue();
    }

    public void riattivaIscrizioneAnnullata(long iscrizioneId) {
        String sql = """
                UPDATE iscrizione
                SET stato = 'CONFERMATA', data_modifica = NOW(6)
                WHERE iscrizione_id = :iscrizioneId AND stato = 'ANNULLATA'
                """;
        int aggiornate = jdbc.update(sql, Map.of("iscrizioneId", iscrizioneId));
        if (aggiornate != 1) {
            throw new IllegalStateException("L'iscrizione annullata non è stata riattivata.");
        }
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
