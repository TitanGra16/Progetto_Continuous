package it.univaq.kartplay.race.repository;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

/** Accesso JDBC ai risultati e ai controlli locali sulla gara in {@code race_db} (UE-18). */
@Repository
public class RisultatoRepository {

    private final NamedParameterJdbcTemplate jdbc;

    public RisultatoRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * Blocca la riga di riferimento della gara nella transazione corrente tramite {@code FOR UPDATE}.
     *
     * @param garaId identificativo della gara
     * @return {@code true} se esiste un riferimento locale per la gara, {@code false} altrimenti
     */
    public boolean bloccaGaraRiferimento(long garaId) {
        String sql = """
                SELECT gara_id
                FROM gara_riferimento
                WHERE gara_id = :garaId
                FOR UPDATE
                """;
        List<Long> righe = jdbc.queryForList(sql, Map.of("garaId", garaId), Long.class);
        return !righe.isEmpty();
    }

    /**
     * Verifica se i risultati della gara sono già stati pubblicati.
     *
     * @param garaId identificativo della gara
     * @return {@code true} se la data di pubblicazione è presente
     */
    public boolean risultatiPubblicati(long garaId) {
        String sql = """
                SELECT COUNT(*)
                FROM gara_riferimento
                WHERE gara_id = :garaId
                  AND data_pubblicazione_risultati IS NOT NULL
                """;
        Long numero = jdbc.queryForObject(sql, Map.of("garaId", garaId), Long.class);
        return numero != null && numero > 0;
    }

    /**
     * Recupera lo stato di un'iscrizione appartenente alla gara indicata.
     *
     * @param garaId identificativo della gara
     * @param iscrizioneId identificativo dell'iscrizione
     * @return stato dell'iscrizione ({@code CONFERMATA} o {@code ANNULLATA}), oppure vuoto se non trovata
     */
    public Optional<String> trovaStatoIscrizione(long garaId, long iscrizioneId) {
        String sql = """
                SELECT stato
                FROM iscrizione
                WHERE iscrizione_id = :iscrizioneId
                  AND gara_id = :garaId
                """;
        List<String> stati = jdbc.queryForList(
                sql,
                Map.of("iscrizioneId", iscrizioneId, "garaId", garaId),
                String.class);
        return stati.stream().findFirst();
    }

    /**
     * Verifica se esiste già un risultato registrato per l'iscrizione indicata.
     *
     * @param iscrizioneId identificativo dell'iscrizione
     * @return {@code true} se è già presente un tempo registrato
     */
    public boolean esisteRisultato(long iscrizioneId) {
        String sql = """
                SELECT COUNT(*)
                FROM risultato
                WHERE iscrizione_id = :iscrizioneId
                """;
        Long numero = jdbc.queryForObject(sql, Map.of("iscrizioneId", iscrizioneId), Long.class);
        return numero != null && numero > 0;
    }

    /**
     * Inserisce il primo tempo migliore per un'iscrizione confermata.
     *
     * @param iscrizioneId identificativo dell'iscrizione
     * @param tempoMiglioreMs miglior tempo in millisecondi
     */
    public void inserisciRisultato(long iscrizioneId, long tempoMiglioreMs) {
        String sql = """
                INSERT INTO risultato (iscrizione_id, tempo_migliore_ms, data_creazione, data_modifica)
                VALUES (:iscrizioneId, :tempoMiglioreMs, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6))
                """;
        jdbc.update(sql, Map.of("iscrizioneId", iscrizioneId, "tempoMiglioreMs", tempoMiglioreMs));
    }

    /**
     * Aggiorna il tempo migliore già registrato per un'iscrizione confermata.
     *
     * @param iscrizioneId identificativo dell'iscrizione
     * @param tempoMiglioreMs nuovo tempo migliore in millisecondi
     */
    public void aggiornaRisultato(long iscrizioneId, long tempoMiglioreMs) {
        String sql = """
                UPDATE risultato
                SET tempo_migliore_ms = :tempoMiglioreMs,
                    data_modifica = UTC_TIMESTAMP(6)
                WHERE iscrizione_id = :iscrizioneId
                """;
        jdbc.update(sql, Map.of("iscrizioneId", iscrizioneId, "tempoMiglioreMs", tempoMiglioreMs));
    }

    /**
     * Recupera i risultati della gara.
     *
     * @param garaId identificativo della gara
     * @return lista di mappe contenenti i risultati
     */
    public List<Map<String, Object>> recuperaRisultati(long garaId) {
        String sql = """
                SELECT i.iscrizione_id, i.utente_id, i.stato, r.tempo_migliore_ms
                FROM iscrizione i
                LEFT JOIN risultato r ON i.iscrizione_id = r.iscrizione_id
                WHERE i.gara_id = :garaId
                    AND i.stato = 'CONFERMATA'
        """;

        List<Map<String, Object>> risultati = jdbc.queryForList(sql, Map.of("garaId", garaId));
        return risultati;
    }
}
