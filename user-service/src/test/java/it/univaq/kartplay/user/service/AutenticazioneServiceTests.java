package it.univaq.kartplay.user.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import it.univaq.kartplay.user.datamodel.Ruolo;
import it.univaq.kartplay.user.datamodel.Utente;
import it.univaq.kartplay.user.dto.RegistrazioneRequest;
import it.univaq.kartplay.user.dto.RegistrazioneResponse;
import it.univaq.kartplay.user.exception.EmailGiaRegistrataException;
import it.univaq.kartplay.user.repository.UtenteRepository;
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
}
