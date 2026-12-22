package it.univaq.kartplay.user.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
import java.time.Instant;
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

    /**
     * Verifica che la registrazione salvi un nuovo {@link Ruolo#CLIENTE}
     * con email normalizzata e password cifrata in BCrypt.
     */
    @Test
    void registraNuovoCliente() {
        RegistrazioneRequest richiesta = new RegistrazioneRequest(
                "  Mario ", " Rossi  ", "  Mario.Rossi@Example.COM ", "Password123!");

        RegistrazioneResponse risposta = autenticazioneService.registra(richiesta);

        assertNotNull(risposta.utenteId());
        assertEquals("Mario", risposta.nome());
        assertEquals("Rossi", risposta.cognome());
        assertEquals("mario.rossi@example.com", risposta.email());
        assertEquals("CLIENTE", risposta.ruolo());

        assertTrue(utenteRepository.existsByEmail("mario.rossi@example.com"));

        Utente salvato = utenteRepository.findById(risposta.utenteId()).orElseThrow();
        assertEquals(Ruolo.CLIENTE, salvato.getRuolo());
        assertNotNull(salvato.getDataCreazione());

        String hashSalvato = jdbcTemplate.queryForObject(
                "SELECT hash_password FROM utente WHERE utente_id = ?",
                String.class,
                risposta.utenteId());
        assertNotEquals("Password123!", hashSalvato);
        assertTrue(passwordEncoder.matches("Password123!", hashSalvato));
    }

    /**
     * Verifica che una seconda registrazione con la stessa email (anche con maiuscole diverse)
     * lanci {@link EmailGiaRegistrataException} senza salvare duplicati.
     */
    @Test
    void rifiutaEmailGiaRegistrata() {
        autenticazioneService.registra(
                new RegistrazioneRequest("Mario", "Rossi", "mario.rossi@example.com", "Password123!"));

        RegistrazioneRequest duplicata = new RegistrazioneRequest(
                "Luigi", "Verdi", "  MARIO.ROSSI@Example.com ", "AltraPassword123!");

        assertThrows(EmailGiaRegistrataException.class, () -> autenticazioneService.registra(duplicata));
        assertEquals(1, utenteRepository.count());
    }

    /**
     * Verifica che una richiesta con dati non validi lanci {@link IllegalArgumentException}
     * senza salvare alcun utente.
     */
    @Test
    void rifiutaDatiNonValidi() {
        RegistrazioneRequest nonValida = new RegistrazioneRequest(
                "Mario", "Rossi", "email-non-valida", "Password123!");

        assertThrows(IllegalArgumentException.class, () -> autenticazioneService.registra(nonValida));
        assertEquals(0, utenteRepository.count());
    }

    /**
     * Verifica che un accesso valido restituisca un token di 43 caratteri con scadenza futura
     * e che {@code verificaSessione} riconosca la sessione appena aperta.
     */
    @Test
    void accediEVerificaSessione() {
        RegistrazioneResponse utente = registraMario();

        AccessoResponse accesso = autenticazioneService.accedi(
                new AccessoRequest("  MARIO.ROSSI@Example.com ", "Password123!"));

        assertEquals(utente.utenteId(), accesso.utenteId());
        assertEquals("CLIENTE", accesso.ruolo());
        assertEquals(43, accesso.credenzialeAccesso().length());
        assertTrue(accesso.dataScadenza().isAfter(Instant.now()));

        VerificaSessioneResponse verifica = autenticazioneService.verificaSessione(accesso.credenzialeAccesso());
        assertEquals(utente.utenteId(), verifica.utenteId());
        assertEquals("CLIENTE", verifica.ruolo());
        assertEquals(accesso.dataScadenza(), verifica.dataScadenza());
    }

    /**
     * Verifica che un accesso con password errata o email inesistente sollevi
     * {@link CredenzialiNonValideException}.
     */
    @Test
    void rifiutaAccessoConCredenzialiErrate() {
        registraMario();

        assertThrows(CredenzialiNonValideException.class, () -> autenticazioneService.accedi(
                new AccessoRequest("mario.rossi@example.com", "PasswordSbagliata!")));
        assertThrows(CredenzialiNonValideException.class, () -> autenticazioneService.accedi(
                new AccessoRequest("inesistente@example.com", "Password123!")));
    }

    /**
     * Verifica che un token con data di scadenza già trascorsa venga rifiutato
     * da {@code verificaSessione} con {@link CredenzialiNonValideException}.
     */
    @Test
    void verificaTokenScadutoNegata() {
        registraMario();
        AccessoResponse accesso = autenticazioneService.accedi(
                new AccessoRequest("mario.rossi@example.com", "Password123!"));

        // Simula una sessione scaduta un minuto fa salvando la scadenza tramite repository.
        Utente utente = utenteRepository.findById(accesso.utenteId()).orElseThrow();
        utente.impostaSessione(utente.getHashCredenziale(), LocalDateTime.now(ZoneOffset.UTC).minusMinutes(1));
        utenteRepository.save(utente);

        assertThrows(CredenzialiNonValideException.class,
                () -> autenticazioneService.verificaSessione(accesso.credenzialeAccesso()));
    }

    /**
     * Verifica che un secondo accesso sullo stesso account invalidi il token precedente
     * mantenendo valido soltanto quello nuovo.
     */
    @Test
    void secondoLoginInvalidaVecchioToken() {
        registraMario();
        AccessoResponse primoAccesso = autenticazioneService.accedi(
                new AccessoRequest("mario.rossi@example.com", "Password123!"));
        AccessoResponse secondoAccesso = autenticazioneService.accedi(
                new AccessoRequest("mario.rossi@example.com", "Password123!"));

        assertThrows(CredenzialiNonValideException.class,
                () -> autenticazioneService.verificaSessione(primoAccesso.credenzialeAccesso()));

        VerificaSessioneResponse verifica = autenticazioneService.verificaSessione(
                secondoAccesso.credenzialeAccesso());
        assertEquals(secondoAccesso.utenteId(), verifica.utenteId());
    }

    /**
     * Verifica che il logout invalidi subito il token e sia idempotente se ripetuto.
     */
    @Test
    void esciInvalidaSessioneEdEIdempotente() {
        registraMario();
        AccessoResponse accesso = autenticazioneService.accedi(
                new AccessoRequest("mario.rossi@example.com", "Password123!"));

        autenticazioneService.esci(accesso.credenzialeAccesso());

        assertThrows(CredenzialiNonValideException.class,
                () -> autenticazioneService.verificaSessione(accesso.credenzialeAccesso()));

        // Ripetere il logout con il token già revocato non genera errori.
        autenticazioneService.esci(accesso.credenzialeAccesso());
    }

    /**
     * Verifica che un logout effettuato con un token vecchio non revochi una nuova
     * sessione aperta successivamente dallo stesso utente.
     */
    @Test
    void esciConVecchioTokenNonInvalidaNuovaSessione() {
        registraMario();
        AccessoResponse primoAccesso = autenticazioneService.accedi(
                new AccessoRequest("mario.rossi@example.com", "Password123!"));
        AccessoResponse secondoAccesso = autenticazioneService.accedi(
                new AccessoRequest("mario.rossi@example.com", "Password123!"));

        // Logout con il token del primo accesso.
        autenticazioneService.esci(primoAccesso.credenzialeAccesso());

        // La sessione più recente deve restare attiva.
        VerificaSessioneResponse verifica = autenticazioneService.verificaSessione(
                secondoAccesso.credenzialeAccesso());
        assertEquals(secondoAccesso.utenteId(), verifica.utenteId());
    }

    private RegistrazioneResponse registraMario() {
        return autenticazioneService.registra(
                new RegistrazioneRequest("Mario", "Rossi", "mario.rossi@example.com", "Password123!"));
    }
}
