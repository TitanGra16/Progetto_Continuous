package it.univaq.kartplay.booking.service;

import it.univaq.kartplay.booking.datamodel.Gara;
import it.univaq.kartplay.booking.datamodel.OccupazioneTracciato;
import it.univaq.kartplay.booking.datamodel.OccupazioneTracciato.TipoOccupazione;
import it.univaq.kartplay.booking.datamodel.Tracciato;
import it.univaq.kartplay.booking.dto.GaraRequest;
import it.univaq.kartplay.booking.dto.GaraResponse;
import it.univaq.kartplay.booking.dto.SessioneElencoResponse;
import it.univaq.kartplay.booking.dto.GaraElencoResponse;
import it.univaq.kartplay.booking.exception.TracciatoNonAttivoException;
import it.univaq.kartplay.booking.exception.TracciatoNonTrovatoException;
import it.univaq.kartplay.booking.repository.OccupazioneTracciatoRepository;
import it.univaq.kartplay.booking.repository.GaraRepository;
import it.univaq.kartplay.booking.repository.TracciatoRepository;
import it.univaq.kartplay.booking.validation.GaraValidator;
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

@Service
public class GaraService {

    private final GaraRepository garaRepository;
    private final TracciatoRepository tracciatoRepository;
    private final OccupazioneTracciatoRepository occupazioneRepository;
    private final JdbcTemplate jdbcTemplate;

    public GaraService(
        GaraRepository garaRepository,
        TracciatoRepository tracciatoRepository,
        OccupazioneTracciatoRepository occupazioneRepository,
        JdbcTemplate jdbcTemplate) {
            this.garaRepository = garaRepository;
            this.tracciatoRepository = tracciatoRepository;
            this.occupazioneRepository = occupazioneRepository;
            this.jdbcTemplate = jdbcTemplate;
    }

    @Transactional(readOnly = true)
    public List<GaraElencoResponse> elencoGare() {

        StringBuilder sql = new StringBuilder("""
                SELECT g.gara_id AS gara_id,
                       o.tracciato_id AS tracciato_id,
                       g.nome AS nome,
                       t.nome AS nome_tracciato,
                       o.data_ora_inizio AS data_ora_inizio,
                       o.data_ora_fine AS data_ora_fine,
                       o.capienza_richiesta AS capienza,
                       COUNT(p.prenotazione_id) AS posti_occupati,
                       GREATEST(0, o.capienza_richiesta - COUNT(p.prenotazione_id)) AS posti_disponibili,
                       CASE WHEN COUNT(p.prenotazione_id) < o.capienza_richiesta
                            THEN TRUE ELSE FALSE END AS prenotabile
                FROM gara g
                JOIN occupazione_tracciato o ON o.occupazione_id = g.occupazione_id
                JOIN tracciato t ON t.tracciato_id = o.tracciato_id
                LEFT JOIN prenotazione p
                       ON p.gara_id = g.gara_id
                      AND p.stato = 'CONFERMATA'
                WHERE o.tipo_occupazione = 'GARA'
                  AND t.attivo = TRUE
                """);

        List<Object> parametri = new ArrayList<>();
        parametri.add(LocalDateTime.now(ZoneOffset.UTC));


        sql.append("""
                
                GROUP BY g.gara_id, o.tracciato_id, g.nome, t.nome,
                         o.data_ora_inizio, o.data_ora_fine, o.capienza_richiesta
                ORDER BY o.data_ora_inizio ASC
                """);

        return jdbcTemplate.query(
                sql.toString(),
                (risultato, indice) -> new GaraElencoResponse(
                        risultato.getLong("gara_id"),
                        risultato.getLong("tracciato_id"),
                        risultato.getString("nome"),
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

    @Transactional
    public GaraResponse crea(GaraRequest richiesta) {
        GaraRequest dati = GaraValidator.validaCreazione(richiesta);
        Tracciato tracciato = tracciatoRepository.trovaPerModifica(dati.tracciatoId())
                .orElseThrow(TracciatoNonTrovatoException::new);
        
        if (!tracciato.isAttivo()) {
            throw new TracciatoNonAttivoException();
        }
        if (!dati.dataOraInizio().isAfter(Instant.now())) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT, "L'orario della sessione deve essere futuro."
            );
        }
        if (dati.capienza() > tracciato.getCapienzaMassima()) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT, "La capienza della gara supera quella del tracciato.");
        }

        LocalDateTime dataOraInizio = LocalDateTime.ofInstant(dati.dataOraInizio(), ZoneOffset.UTC);
        LocalDateTime dataOraFine = dataOraInizio.plusMinutes(dati.durataMinuti());
        if (occupazioneRepository.esisteSovrapposizione(
            dati.tracciatoId(), dataOraInizio, dataOraFine)) {
                throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "La gara si sovrappone a un'altra attività sul tracciato."
                );
        }

        OccupazioneTracciato occupazione = occupazioneRepository.save(new OccupazioneTracciato(
            tracciato.getId(),
            TipoOccupazione.GARA,
            dataOraInizio,
            dataOraFine,
            dati.capienza()));
        Gara gara = garaRepository.save(new Gara(dati.nome(), occupazione.getOccupazioneId()));

        return GaraResponse.da(gara, occupazione);
    }
    
}
