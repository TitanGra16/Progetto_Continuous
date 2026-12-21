package it.univaq.kartplay.user.service;

import it.univaq.kartplay.user.datamodel.Ruolo;
import it.univaq.kartplay.user.datamodel.Utente;
import it.univaq.kartplay.user.dto.RegistrazioneRequest;
import it.univaq.kartplay.user.dto.RegistrazioneResponse;
import it.univaq.kartplay.user.exception.EmailGiaRegistrataException;
import it.univaq.kartplay.user.repository.UtenteRepository;
import it.univaq.kartplay.user.validation.RegistrazioneValidator;
import java.sql.SQLException;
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

    private final UtenteRepository utenteRepository;
    private final PasswordEncoder passwordEncoder;

    /**
     * Crea il servizio di autenticazione con le dipendenze necessarie.
     *
     * @param utenteRepository repository per l'accesso agli utenti persistenti
     * @param passwordEncoder codificatore BCrypt per l'hashing delle password
     */
    public AutenticazioneService(UtenteRepository utenteRepository,
                                 PasswordEncoder passwordEncoder) {
        this.utenteRepository = utenteRepository;
        this.passwordEncoder = passwordEncoder;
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