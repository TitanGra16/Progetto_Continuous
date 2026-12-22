package it.univaq.kartplay.user.service;

import it.univaq.kartplay.user.datamodel.Ruolo;
import it.univaq.kartplay.user.datamodel.Utente;
import it.univaq.kartplay.user.dto.AccessoRequest;
import it.univaq.kartplay.user.dto.AccessoResponse;
import it.univaq.kartplay.user.dto.RegistrazioneRequest;
import it.univaq.kartplay.user.dto.RegistrazioneResponse;
import it.univaq.kartplay.user.dto.VerificaSessioneResponse;
import it.univaq.kartplay.user.exception.CredenzialiNonValideException;
import it.univaq.kartplay.user.exception.EmailGiaRegistrataException;
import it.univaq.kartplay.user.repository.UtenteRepository;
import it.univaq.kartplay.user.validation.RegistrazioneValidator;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Locale;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Servizio applicativo per la gestione dell'autenticazione e della registrazione
 * degli utenti di Kart Play.
 */
@Service
public class AutenticazioneService {

    private static final Duration DURATA_SESSIONE = Duration.ofHours(8);

    private final UtenteRepository utenteRepository;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;

    /**
     * Crea il servizio di autenticazione con le dipendenze necessarie.
     *
     * @param utenteRepository repository per l'accesso agli utenti persistenti
     * @param passwordEncoder codificatore BCrypt per l'hashing delle password
     * @param tokenService servizio per la generazione e l'hashing SHA-256 dei token di sessione
     */
    public AutenticazioneService(UtenteRepository utenteRepository,
                                 PasswordEncoder passwordEncoder,
                                 TokenService tokenService) {
        this.utenteRepository = utenteRepository;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;
    }

    /**
     * Registra un nuovo account cliente dopo aver validato e normalizzato i dati in ingresso.
     *
     * <p>La password viene salvata esclusivamente come hash BCrypt e il ruolo assegnato
     * è sempre {@link Ruolo#CLIENTE}.
     *
     * @param richiesta dati di registrazione inviati dal client
     * @return riepilogo dell'utente creato
     * @throws IllegalArgumentException se uno o più campi della richiesta non sono validi
     * @throws EmailGiaRegistrataException se esiste già un account associato alla stessa email
     */
    @Transactional
    public RegistrazioneResponse registra(RegistrazioneRequest richiesta) {
        RegistrazioneRequest dati = RegistrazioneValidator.valida(richiesta);

        if (utenteRepository.existsByEmail(dati.email())) {
            throw new EmailGiaRegistrataException();
        }

        Utente utente = new Utente(
                dati.nome(),
                dati.cognome(),
                dati.email(),
                passwordEncoder.encode(dati.password()),
                Ruolo.CLIENTE
        );

        Utente salvato = salvaUtente(utente);

        return new RegistrazioneResponse(
                salvato.getId(),
                salvato.getNome(),
                salvato.getCognome(),
                salvato.getEmail(),
                salvato.getRuolo().name()
        );
    }

    /**
     * Autentica un utente e apre una nuova sessione della durata di otto ore.
     *
     * <p>L'eventuale sessione precedente dello stesso account viene sostituita
     * memorizzando l'hash SHA-256 del nuovo token opaco e la nuova data di scadenza
     * in UTC; il token in chiaro viene restituito una sola volta al client.
     *
     * @param richiesta credenziali di accesso inviate dal client
     * @return dati della sessione aperta comprensivi di token opaco e scadenza UTC
     * @throws IllegalArgumentException se richiesta, email o password non sono validi
     * @throws CredenzialiNonValideException se l'email non esiste o la password è errata
     */
    @Transactional
    public AccessoResponse accedi(AccessoRequest richiesta) {
        Utente utente = verificaCredenziali(richiesta);

        String token = tokenService.generaToken();
        byte[] hashToken = tokenService.calcolaHash(token);
        Instant scadenza = Instant.now().truncatedTo(ChronoUnit.MICROS).plus(DURATA_SESSIONE);

        utente.impostaSessione(hashToken, LocalDateTime.ofInstant(scadenza, ZoneOffset.UTC));
        utenteRepository.save(utente);

        return new AccessoResponse(
                utente.getId(),
                utente.getRuolo().name(),
                token,
                scadenza
        );
    }

    /**
     * Verifica la validità di una credenziale di sessione calcolandone l'hash SHA-256,
     * cercando l'utente corrispondente su database e controllando la scadenza in UTC.
     *
     * @param credenziale token opaco presentato dall'utente
     * @return identificativo utente, ruolo e scadenza UTC se la sessione è attiva e valida
     * @throws CredenzialiNonValideException se la credenziale è vuota, inesistente, revocata o scaduta
     */
    @Transactional(readOnly = true)
    public VerificaSessioneResponse verificaSessione(String credenziale) {
        if (credenziale == null || credenziale.isBlank()) {
            throw new CredenzialiNonValideException();
        }

        byte[] hash = tokenService.calcolaHash(credenziale);

        Utente utente = utenteRepository.findByHashCredenziale(hash)
                .orElseThrow(CredenzialiNonValideException::new);

        LocalDateTime scadenza = utente.getDataScadenzaSessione();

        if (scadenza == null || !scadenza.isAfter(LocalDateTime.now(ZoneOffset.UTC))) {
            throw new CredenzialiNonValideException();
        }

        return new VerificaSessioneResponse(
                utente.getId(),
                utente.getRuolo().name(),
                scadenza.toInstant(ZoneOffset.UTC)
        );
    }

    /**
     * Revoca la sessione associata al token opaco presentato eseguendo un aggiornamento
     * atomico condizionato all'hash SHA-256.
     *
     * <p>L'operazione è idempotente: se il token è già stato revocato o sostituito da un
     * accesso più recente, non modifica altre sessioni e termina senza errori.
     *
     * @param credenziale token opaco in chiaro da revocare
     * @throws CredenzialiNonValideException se la credenziale è {@code null} o vuota
     */
    @Transactional
    public void esci(String credenziale) {
        if (credenziale == null || credenziale.isBlank()) {
            throw new CredenzialiNonValideException();
        }

        byte[] hash = tokenService.calcolaHash(credenziale);
        utenteRepository.invalidaSessione(hash);
    }

    /**
     * Verifica le credenziali fornite per l'accesso normalizzando l'email e confrontando
     * la password in chiaro con l'hash BCrypt memorizzato.
     *
     * <p>Per non rivelare se un indirizzo email è registrato o meno, sia un'email
     * inesistente sia una password errata sollevano la stessa
     * {@link CredenzialiNonValideException}.
     *
     * @param richiesta credenziali di accesso inviate dal client
     * @return entità {@link Utente} autenticata
     * @throws IllegalArgumentException se richiesta, email o password sono mancanti o vuote
     * @throws CredenzialiNonValideException se l'email non esiste o la password non corrisponde
     */
    @Transactional(readOnly = true)
    public Utente verificaCredenziali(AccessoRequest richiesta) {
        if (richiesta == null) {
            throw new IllegalArgumentException("Richiesta mancante");
        }
        if (richiesta.email() == null || richiesta.email().isBlank()) {
            throw new IllegalArgumentException("Email obbligatoria");
        }
        if (richiesta.password() == null || richiesta.password().isBlank()) {
            throw new IllegalArgumentException("Password obbligatoria");
        }
        if (richiesta.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalArgumentException("Password troppo lunga");
        }

        String email = richiesta.email().strip().toLowerCase(Locale.ROOT);

        Utente utente = utenteRepository.findByEmail(email)
                .orElseThrow(CredenzialiNonValideException::new);

        if (!passwordEncoder.matches(richiesta.password(), utente.getHashPassword())) {
            throw new CredenzialiNonValideException();
        }

        return utente;
    }

    private Utente salvaUtente(Utente utente) {
        try {
            return utenteRepository.saveAndFlush(utente);
        } catch (DataIntegrityViolationException e) {
            // 1062 = ER_DUP_ENTRY in MySQL (violazione del vincolo UNIQUE sull'email)
            if (e.getMostSpecificCause() instanceof SQLException sql
                    && sql.getErrorCode() == 1062) {
                throw new EmailGiaRegistrataException();
            }
            throw e;
        }
    }
}