package it.univaq.kartplay.booking.service;

import it.univaq.kartplay.booking.datamodel.OccupazioneTracciato;
import it.univaq.kartplay.booking.datamodel.OccupazioneTracciato.TipoOccupazione;
import it.univaq.kartplay.booking.datamodel.Sessione;
import it.univaq.kartplay.booking.datamodel.Tracciato;
import it.univaq.kartplay.booking.dto.SessioneRequest;
import it.univaq.kartplay.booking.dto.SessioneResponse;
import it.univaq.kartplay.booking.exception.TracciatoNonAttivoException;
import it.univaq.kartplay.booking.exception.TracciatoNonTrovatoException;
import it.univaq.kartplay.booking.repository.OccupazioneTracciatoRepository;
import it.univaq.kartplay.booking.repository.SessioneRepository;
import it.univaq.kartplay.booking.repository.TracciatoRepository;
import it.univaq.kartplay.booking.validation.SessioneValidator;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** Gestisce le regole applicative e la creazione delle sessioni del Booking Service. */
@Service
public class SessioneService {

    private final SessioneRepository sessioneRepository;
    private final TracciatoRepository tracciatoRepository;
    private final OccupazioneTracciatoRepository occupazioneRepository;

    public SessioneService(
            SessioneRepository sessioneRepository,
            TracciatoRepository tracciatoRepository,
            OccupazioneTracciatoRepository occupazioneRepository) {
        this.sessioneRepository = sessioneRepository;
        this.tracciatoRepository = tracciatoRepository;
        this.occupazioneRepository = occupazioneRepository;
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
        if (!dati.dataOraInizio().isAfter(LocalDateTime.now(ZoneOffset.UTC))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "L'orario della sessione deve essere futuro.");
        }
        if (dati.capienza() > tracciato.getCapienzaMassima()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "La capienza della sessione supera quella del tracciato.");
        }

        LocalDateTime dataOraFine = dati.dataOraInizio().plusMinutes(dati.durataMinuti());
        if (occupazioneRepository.esisteSovrapposizione(
                dati.tracciatoId(), dati.dataOraInizio(), dataOraFine)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "La sessione si sovrappone a un'altra attività sul tracciato.");
        }

        OccupazioneTracciato occupazione = occupazioneRepository.save(new OccupazioneTracciato(
                tracciato.getId(),
                TipoOccupazione.SESSIONE,
                dati.dataOraInizio(),
                dataOraFine,
                dati.capienza()));
        Sessione sessione = sessioneRepository.save(new Sessione(occupazione.getOccupazioneId()));

        return SessioneResponse.da(sessione, occupazione);
    }
}
