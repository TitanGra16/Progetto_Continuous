package it.univaq.kartplay.user.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import it.univaq.kartplay.user.datamodel.Utente;
import it.univaq.kartplay.user.dto.AccessoRequest;
import it.univaq.kartplay.user.dto.AccessoResponse;
import it.univaq.kartplay.user.dto.RegistrazioneRequest;
import it.univaq.kartplay.user.dto.RegistrazioneResponse;
import it.univaq.kartplay.user.dto.VerificaSessioneResponse;
import it.univaq.kartplay.user.exception.CredenzialiNonValideException;
import it.univaq.kartplay.user.repository.UtenteRepository;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;

/** Test di integrazione su database MySQL per {@link AutenticazioneService}. */
@SpringBootTest
class AutenticazioneServiceTests {

    @Autowired
    private AutenticazioneService autenticazioneService;

    @Autowired
    private UtenteRepository utenteRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    /** Svuota la tabella {@code utente} prima di ogni test. */
    @BeforeEach
    void pulisciUtenti() {
        utenteRepository.deleteAll();
    }

    /** Verifica che la password venga salvata su database come hash BCrypt e non in chiaro. */
    @Test
    void registraSalvaPasswordCifrata() {
        RegistrazioneResponse risposta = registraMario();

        String hashSalvato = jdbcTemplate.queryForObject(
                "SELECT hash_password FROM utente WHERE utente_id = ?",
                String.class,
                risposta.utenteId());
        assertNotEquals("Password123!", hashSalvato);
        assertTrue(passwordEncoder.matches("Password123!", hashSalvato));
    }

    /** Verifica che una sessione con scadenza già trascorsa venga rifiutata. */
    @Test
    void verificaTokenScadutoNegata() {
        registraMario();
        AccessoResponse accesso = accediMario();

        Utente utente = utenteRepository.findById(accesso.utenteId()).orElseThrow();
        utente.impostaSessione(utente.getHashCredenziale(), LocalDateTime.now(ZoneOffset.UTC).minusMinutes(1));
        utenteRepository.save(utente);

        assertThrows(CredenzialiNonValideException.class,
                () -> autenticazioneService.verificaSessione(accesso.credenzialeAccesso()));
    }

    /** Verifica che un secondo login invalidi il token del primo accesso. */
    @Test
    void secondoLoginInvalidaVecchioToken() {
        registraMario();
        AccessoResponse primo = accediMario();
        AccessoResponse secondo = accediMario();

        assertThrows(CredenzialiNonValideException.class,
                () -> autenticazioneService.verificaSessione(primo.credenzialeAccesso()));

        VerificaSessioneResponse verifica = autenticazioneService.verificaSessione(secondo.credenzialeAccesso());
        assertEquals(secondo.utenteId(), verifica.utenteId());
    }

    /** Verifica che il logout con un token vecchio non revochi una sessione più recente. */
    @Test
    void esciConVecchioTokenNonInvalidaNuovaSessione() {
        registraMario();
        AccessoResponse primo = accediMario();
        AccessoResponse secondo = accediMario();

        autenticazioneService.esci(primo.credenzialeAccesso());

        VerificaSessioneResponse verifica = autenticazioneService.verificaSessione(secondo.credenzialeAccesso());
        assertEquals(secondo.utenteId(), verifica.utenteId());
    }

    private RegistrazioneResponse registraMario() {
        return autenticazioneService.registra(
                new RegistrazioneRequest("Mario", "Rossi", "mario.rossi@example.com", "Password123!"));
    }

    private AccessoResponse accediMario() {
        return autenticazioneService.accedi(
                new AccessoRequest("mario.rossi@example.com", "Password123!"));
    }
}
