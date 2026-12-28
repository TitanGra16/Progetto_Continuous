package it.univaq.kartplay.booking.service;

import it.univaq.kartplay.booking.datamodel.OccupazioneTracciato;
import it.univaq.kartplay.booking.datamodel.OccupazioneTracciato.TipoOccupazione;
import it.univaq.kartplay.booking.datamodel.Sessione;
import it.univaq.kartplay.booking.datamodel.Tracciato;
import it.univaq.kartplay.booking.dto.SessioneElencoResponse;
import it.univaq.kartplay.booking.dto.SessioneRequest;
import it.univaq.kartplay.booking.dto.SessioneResponse;
import it.univaq.kartplay.booking.exception.TracciatoNonAttivoException;
import it.univaq.kartplay.booking.exception.TracciatoNonTrovatoException;
import it.univaq.kartplay.booking.repository.OccupazioneTracciatoRepository;
import it.univaq.kartplay.booking.repository.SessioneRepository;
import it.univaq.kartplay.booking.repository.TracciatoRepository;
import it.univaq.kartplay.booking.validation.SessioneValidator;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Gestisce la consultazione e le regole applicative delle sessioni del Booking Service. */
@Service
public class SessioneService {

    private final SessioneRepository sessioneRepository;
    private final TracciatoRepository tracciatoRepository;
    private final OccupazioneTracciatoRepository occupazioneRepository;
    private final JdbcTemplate jdbcTemplate;

    public SessioneService(
            SessioneRepository sessioneRepository,
            TracciatoRepository tracciatoRepository,
            OccupazioneTracciatoRepository occupazioneRepository,
            JdbcTemplate jdbcTemplate) {
        this.sessioneRepository = sessioneRepository;
        this.tracciatoRepository = tracciatoRepository;
        this.occupazioneRepository = occupazioneRepository;
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * Restituisce le sessioni future con capienza e disponibilità aggiornate,
     * applicando gli eventuali filtri facoltativi per tracciato e intervallo UTC.
     *
     * @param tracciatoId filtro facoltativo sull'identificativo del tracciato
     * @param da filtro facoltativo: inizio minimo della sessione (inclusivo, UTC)
     * @param a filtro facoltativo: inizio massimo della sessione (inclusivo, UTC)
     * @return elenco ordinato cronologicamente delle sessioni future corrispondenti
     * @throws IllegalArgumentException se {@code tracciatoId} non è positivo o {@code a} precede {@code da}
     */
    @Transactional(readOnly = true)
    public List<SessioneElencoResponse> elencoFuture(Long tracciatoId, Instant da, Instant a) {
        if (tracciatoId != null && tracciatoId <= 0) {
            throw new IllegalArgumentException("L'identificativo del tracciato deve essere un numero positivo.");
        }
        if (da != null && a != null && a.isBefore(da)) {
            throw new IllegalArgumentException("La data di fine intervallo non può precedere la data di inizio.");
        }

        StringBuilder sql = new StringBuilder("""
                SELECT s.sessione_id AS sessione_id,
                       o.tracciato_id AS tracciato_id,
                       t.nome AS nome_tracciato,
                       o.data_ora_inizio AS data_ora_inizio,
                       o.data_ora_fine AS data_ora_fine,
                       o.capienza_richiesta AS capienza,
                       COUNT(p.prenotazione_id) AS posti_occupati,
                       GREATEST(0, o.capienza_richiesta - COUNT(p.prenotazione_id)) AS posti_disponibili,
                       CASE WHEN COUNT(p.prenotazione_id) < o.capienza_richiesta
                            THEN TRUE ELSE FALSE END AS prenotabile
                FROM sessione s
                JOIN occupazione_tracciato o ON o.occupazione_id = s.occupazione_id
                JOIN tracciato t ON t.tracciato_id = o.tracciato_id
                LEFT JOIN prenotazione p
                       ON p.sessione_id = s.sessione_id
                      AND p.stato = 'CONFERMATA'
                WHERE o.tipo_occupazione = 'SESSIONE'
                  AND t.attivo = TRUE
                  AND o.data_ora_inizio > ?
                """);

        List<Object> parametri = new ArrayList<>();
        parametri.add(LocalDateTime.now(ZoneOffset.UTC));

        if (tracciatoId != null) {
            sql.append(" AND o.tracciato_id = ?");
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

        sql.append("""
                
                GROUP BY s.sessione_id, o.tracciato_id, t.nome,
                         o.data_ora_inizio, o.data_ora_fine, o.capienza_richiesta
                ORDER BY o.data_ora_inizio ASC
                """);

        return jdbcTemplate.query(
                sql.toString(),
                (risultato, indice) -> new SessioneElencoResponse(
                        risultato.getLong("sessione_id"),
                        risultato.getLong("tracciato_id"),
                        risultato.getString("nome_tracciato"),
                        LocalDateTime.parse(risultato.getString("data_ora_inizio").replace(' ', 'T'))
                                .toInstant(ZoneOffset.UTC),
                        LocalDateTime.parse(risultato.getString("data_ora_fine").replace(' ', 'T'))
                                .toInstant(ZoneOffset.UTC),
                        risultato.getInt("capienza"),
                        risultato.getLong("posti_occupati"),
                        risultato.getLong("posti_disponibili"),
                        risultato.getBoolean("prenotabile")),
                parametri.toArray());
    }

    /**
     * Crea una sessione e la relativa occupazione del tracciato in un'unica transazione.
     * Blocca il tracciato durante i controlli, così le operazioni concorrenti sullo stesso
     * tracciato vengono coordinate.
     *
     * @param richiesta dati della sessione da creare
     * @return sessione creata con i dati della relativa occupazione
     * @throws IllegalArgumentException se la richiesta contiene dati mancanti o non validi
     * @throws TracciatoNonTrovatoException se il tracciato non esiste
     * @throws TracciatoNonAttivoException se il tracciato è disattivato
     * @throws ResponseStatusException con stato {@code 409 Conflict} se orario, capienza
     *         o intervallo sono in conflitto con i vincoli del centro
     */
    @Transactional
    public SessioneResponse crea(SessioneRequest richiesta) {
        SessioneRequest dati = SessioneValidator.validaCreazione(richiesta);
        Tracciato tracciato = tracciatoRepository.trovaPerModifica(dati.tracciatoId())
                .orElseThrow(TracciatoNonTrovatoException::new);

        if (!tracciato.isAttivo()) {
            throw new TracciatoNonAttivoException();
        }
        if (!dati.dataOraInizio().isAfter(Instant.now())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "L'orario della sessione deve essere futuro.");
        }
        if (dati.capienza() > tracciato.getCapienzaMassima()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "La capienza della sessione supera quella del tracciato.");
        }

        LocalDateTime dataOraInizio = LocalDateTime.ofInstant(dati.dataOraInizio(), ZoneOffset.UTC);
        LocalDateTime dataOraFine = dataOraInizio.plusMinutes(dati.durataMinuti());
        if (occupazioneRepository.esisteSovrapposizione(
                dati.tracciatoId(), dataOraInizio, dataOraFine)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "La sessione si sovrappone a un'altra attività sul tracciato.");
        }

        OccupazioneTracciato occupazione = occupazioneRepository.save(new OccupazioneTracciato(
                tracciato.getId(),
                TipoOccupazione.SESSIONE,
                dataOraInizio,
                dataOraFine,
                dati.capienza()));
        Sessione sessione = sessioneRepository.save(new Sessione(occupazione.getOccupazioneId()));

        return SessioneResponse.da(sessione, occupazione);
    }
}
