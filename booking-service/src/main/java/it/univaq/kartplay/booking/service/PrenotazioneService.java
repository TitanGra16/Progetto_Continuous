package it.univaq.kartplay.booking.service;

import it.univaq.kartplay.booking.client.UserServiceClient;
import it.univaq.kartplay.booking.client.UtenteNome;
import it.univaq.kartplay.booking.datamodel.OccupazioneTracciato;
import it.univaq.kartplay.booking.datamodel.Prenotazione;
import it.univaq.kartplay.booking.datamodel.Prenotazione.Stato;
import it.univaq.kartplay.booking.datamodel.Tracciato;
import it.univaq.kartplay.booking.dto.PrenotazioneElencoResponse;
import it.univaq.kartplay.booking.dto.PrenotazioneResponse;
import it.univaq.kartplay.booking.dto.SessionePrenotazioniResponse;
import it.univaq.kartplay.booking.dto.SessionePrenotazioniResponse.PrenotazioneCliente;
import it.univaq.kartplay.booking.exception.PrenotazioneRifiutataException;
import it.univaq.kartplay.booking.exception.ServizioNonDisponibileException;
import it.univaq.kartplay.booking.exception.SessioneNonTrovataException;
import it.univaq.kartplay.booking.repository.OccupazioneTracciatoRepository;
import it.univaq.kartplay.booking.repository.PrenotazioneRepository;
import it.univaq.kartplay.booking.repository.SessioneRepository;
import it.univaq.kartplay.booking.repository.TracciatoRepository;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

/** Regole di prenotazione delle sessioni (UE-08). */
@Service
public class PrenotazioneService {

    /** Prenotazione confermata e indicazione se è nuova oppure riattivata. */
    public record Esito(PrenotazioneResponse prenotazione, boolean nuova) {
    }

    private final PrenotazioneRepository prenotazioneRepository;
    private final SessioneRepository sessioneRepository;
    private final OccupazioneTracciatoRepository occupazioneRepository;
    private final TracciatoRepository tracciatoRepository;
    private final UserServiceClient userServiceClient;

    public PrenotazioneService(
            PrenotazioneRepository prenotazioneRepository,
            SessioneRepository sessioneRepository,
            OccupazioneTracciatoRepository occupazioneRepository,
            TracciatoRepository tracciatoRepository,
            UserServiceClient userServiceClient) {
        this.prenotazioneRepository = prenotazioneRepository;
        this.sessioneRepository = sessioneRepository;
        this.occupazioneRepository = occupazioneRepository;
        this.tracciatoRepository = tracciatoRepository;
        this.userServiceClient = userServiceClient;
    }

    /**
     * Prenota un posto per il cliente, riattivando la sua eventuale prenotazione annullata.
     *
     * <p>Blocca la sessione, per non superare la capienza, e quelle che si svolgono nello
     * stesso orario, per non dare allo stesso cliente due sessioni sovrapposte.
     * Con READ_COMMITTED i controlli successivi al blocco vedono anche le prenotazioni
     * confermate mentre la richiesta era in attesa.
     *
     * @throws IllegalArgumentException se l'identificativo non è positivo
     * @throws SessioneNonTrovataException se la sessione non esiste
     * @throws PrenotazioneRifiutataException se la sessione è iniziata, su un tracciato
     *         disattivato, già prenotata, sovrapposta a un'altra prenotazione del cliente oppure piena
     */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Esito prenota(Long sessioneId, Long utenteId) {
        if (sessioneId <= 0) {
            throw new IllegalArgumentException("L'identificativo della sessione deve essere un numero positivo.");
        }
        OccupazioneTracciato occupazione = sessioneRepository.findById(sessioneId)
                .flatMap(sessione -> occupazioneRepository.findById(sessione.getOccupazioneId()))
                .orElseThrow(SessioneNonTrovataException::new);
        LocalDateTime inizio = occupazione.getDataOraInizio();
        LocalDateTime fine = occupazione.getDataOraFine();

        // L'elenco comprende anche la sessione richiesta.
        sessioneRepository.bloccaInOrdine(sessioneRepository.trovaIdNellIntervallo(inizio, fine));

        if (!inizio.isAfter(LocalDateTime.now(ZoneOffset.UTC))) {
            throw new PrenotazioneRifiutataException(
                    "ATTIVITA_GIA_INIZIATA", "La sessione è già iniziata e non può più essere prenotata.");
        }
        if (!tracciatoRepository.findById(occupazione.getTracciatoId())
                .map(Tracciato::isAttivo).orElse(false)) {
            throw new PrenotazioneRifiutataException(
                    "TRACCIATO_NON_ATTIVO", "Il tracciato è disattivato e la sessione non può essere prenotata.");
        }
        Prenotazione esistente = prenotazioneRepository
                .findBySessioneIdAndUtenteId(sessioneId, utenteId).orElse(null);
        if (esistente != null && esistente.getStato() == Stato.CONFERMATA) {
            throw new PrenotazioneRifiutataException(
                    "PRENOTAZIONE_ATTIVA_ESISTENTE", "Hai già prenotato questa sessione.");
        }
        if (prenotazioneRepository.esisteConfermataNellIntervallo(utenteId, inizio, fine)) {
            throw new PrenotazioneRifiutataException(
                    "SOVRAPPOSIZIONE", "Hai già prenotato un'altra sessione in questo orario.");
        }
        if (prenotazioneRepository.countBySessioneIdAndStato(sessioneId, Stato.CONFERMATA)
                >= occupazione.getCapienzaRichiesta()) {
            throw new PrenotazioneRifiutataException("POSTI_ESAURITI", "Non ci sono posti disponibili.");
        }

        if (esistente != null) {
            esistente.riattiva();
            return new Esito(PrenotazioneResponse.da(esistente), false);
        }
        Prenotazione nuova = prenotazioneRepository.save(new Prenotazione(sessioneId, utenteId));
        return new Esito(PrenotazioneResponse.da(nuova), true);
    }

    /**
     * Restituisce le prenotazioni del cliente autenticato, eventualmente filtrate per stato (UE-09).
     *
     * @param utenteId identificativo del cliente autenticato
     * @param stato filtro facoltativo sullo stato della prenotazione
     * @return elenco delle prenotazioni del cliente
     */
    @Transactional(readOnly = true)
    public List<PrenotazioneElencoResponse> consultaPrenotazioni(Long utenteId, Stato stato) {
        return prenotazioneRepository.trovaPrenotazioniCliente(utenteId, stato);
    }

    /**
     * Restituisce prenotazioni, nominativi dei clienti e posti residui di una sessione (UE-11).
     *
     * @param sessioneId identificativo della sessione da monitorare
     * @return riepilogo con capienza, posti occupati/disponibili ed elenco delle prenotazioni
     * @throws IllegalArgumentException se l'identificativo della sessione non è positivo
     * @throws SessioneNonTrovataException se la sessione non esiste
     * @throws ServizioNonDisponibileException se lo User Service non è raggiungibile o non restituisce un nominativo
     */
    @Transactional(readOnly = true)
    public SessionePrenotazioniResponse monitoraPrenotazioni(Long sessioneId) {
        if (sessioneId <= 0) {
            throw new IllegalArgumentException("Identificativo della sessione non valido.");
        }

        OccupazioneTracciato occupazione = sessioneRepository.findById(sessioneId)
                .flatMap(sessione -> occupazioneRepository.findById(sessione.getOccupazioneId()))
                .orElseThrow(SessioneNonTrovataException::new);

        List<Prenotazione> prenotazioni = prenotazioneRepository
                .findAllBySessioneIdOrderByIdAsc(sessioneId);

        List<Long> utentiId = prenotazioni.stream()
                .map(Prenotazione::getUtenteId)
                .distinct()
                .toList();

        Map<Long, UtenteNome> nomi = new HashMap<>();
        for (UtenteNome utente : userServiceClient.nomiPubblici(utentiId)) {
            nomi.put(utente.utenteId(), utente);
        }

        List<PrenotazioneCliente> elenco = prenotazioni.stream()
                .map(prenotazione -> {
                    UtenteNome utente = nomi.get(prenotazione.getUtenteId());
                    if (utente == null) {
                        throw new ServizioNonDisponibileException();
                    }
                    return new PrenotazioneCliente(
                            prenotazione.getId(),
                            prenotazione.getUtenteId(),
                            utente.nome(),
                            utente.cognome(),
                            prenotazione.getStato());
                })
                .toList();

        long occupati = prenotazioni.stream()
                .filter(p -> p.getStato() == Stato.CONFERMATA)
                .count();

        int capienza = occupazione.getCapienzaRichiesta();

        return new SessionePrenotazioniResponse(
                sessioneId,
                capienza,
                occupati,
                Math.max(0, capienza - occupati),
                elenco);
    }
}
