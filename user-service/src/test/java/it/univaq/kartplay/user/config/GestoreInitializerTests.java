package it.univaq.kartplay.user.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import it.univaq.kartplay.user.datamodel.Ruolo;
import it.univaq.kartplay.user.datamodel.Utente;
import it.univaq.kartplay.user.dto.RegistrazioneRequest;
import it.univaq.kartplay.user.repository.UtenteRepository;
import it.univaq.kartplay.user.service.AutenticazioneService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;

/** Test di integrazione per {@link GestoreInitializer}. */
@SpringBootTest
class GestoreInitializerTests {

    @Autowired
    private UtenteRepository utenteRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private AutenticazioneService autenticazioneService;

    /** Svuota la tabella {@code utente} prima di ogni test. */
    @BeforeEach
    void pulisciUtenti() {
        utenteRepository.deleteAll();
    }

    /** Verifica la creazione del gestore all'avvio e l'idempotenza su avvii successivi. */
    @Test
    void creaGestoreInModoIdempotente() {
        GestoreInitializer initializer = new GestoreInitializer(
                utenteRepository, passwordEncoder,
                "gestore@kartplay.local", "PasswordGestore123!", "Gestore", "KartPlay");

        initializer.run(new DefaultApplicationArguments());
        initializer.run(new DefaultApplicationArguments());

        assertEquals(1, utenteRepository.count());
        Utente gestore = utenteRepository.findByEmail("gestore@kartplay.local").orElseThrow();
        assertEquals(Ruolo.GESTORE, gestore.getRuolo());
        assertTrue(passwordEncoder.matches("PasswordGestore123!", gestore.getHashPassword()));
    }

    /** Verifica che l'avvio venga bloccato se l'email appartiene già a un cliente. */
    @Test
    void rifiutaSeEmailAppartieneAUnCliente() {
        autenticazioneService.registra(
                new RegistrazioneRequest("Mario", "Rossi", "gestore@kartplay.local", "Password123!"));

        GestoreInitializer initializer = new GestoreInitializer(
                utenteRepository, passwordEncoder,
                "gestore@kartplay.local", "PasswordGestore123!", "Gestore", "KartPlay");

        assertThrows(IllegalStateException.class,
                () -> initializer.run(new DefaultApplicationArguments()));
        assertEquals(Ruolo.CLIENTE,
                utenteRepository.findByEmail("gestore@kartplay.local").orElseThrow().getRuolo());
    }
}
