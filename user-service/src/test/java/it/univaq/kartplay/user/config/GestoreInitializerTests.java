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

/** Test di integrazione su database MySQL per {@link GestoreInitializer}. */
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

    /**
     * Verifica che il gestore venga creato con ruolo {@link Ruolo#GESTORE} e password BCrypt,
     * e che un secondo avvio non crei duplicati.
     */
    @Test
    void creaGestoreAllAvvioInModoIdempotente() {
        GestoreInitializer initializer = new GestoreInitializer(
                utenteRepository,
                passwordEncoder,
                "  Gestore@KartPlay.local ",
                "PasswordGestore123!",
                "Gestore",
                "KartPlay"
        );

        initializer.run(new DefaultApplicationArguments());
        initializer.run(new DefaultApplicationArguments());

        assertEquals(1, utenteRepository.count());
        Utente gestore = utenteRepository.findByEmail("gestore@kartplay.local").orElseThrow();
        assertEquals(Ruolo.GESTORE, gestore.getRuolo());
        assertEquals("Gestore", gestore.getNome());
        assertEquals("KartPlay", gestore.getCognome());
        assertTrue(passwordEncoder.matches("PasswordGestore123!", gestore.getHashPassword()));
    }

    /**
     * Verifica che l'inizializzatore blocchi l'avvio se l'email del gestore appartiene già
     * a un utente registrato come {@link Ruolo#CLIENTE}.
     */
    @Test
    void rifiutaSeEmailAppartieneGiaAUnCliente() {
        autenticazioneService.registra(
                new RegistrazioneRequest("Mario", "Rossi", "gestore@kartplay.local", "Password123!"));

        GestoreInitializer initializer = new GestoreInitializer(
                utenteRepository,
                passwordEncoder,
                "gestore@kartplay.local",
                "PasswordGestore123!",
                "Gestore",
                "KartPlay"
        );

        assertThrows(IllegalStateException.class,
                () -> initializer.run(new DefaultApplicationArguments()));

        Utente rimastoCliente = utenteRepository.findByEmail("gestore@kartplay.local").orElseThrow();
        assertEquals(Ruolo.CLIENTE, rimastoCliente.getRuolo());
    }

    /** Verifica che senza variabili configurate non venga creato alcun account. */
    @Test
    void nessunaOperazioneSeVariabiliVuote() {
        GestoreInitializer initializer = new GestoreInitializer(
                utenteRepository, passwordEncoder, "", "", "Gestore", "KartPlay");

        initializer.run(new DefaultApplicationArguments());

        assertEquals(0, utenteRepository.count());
    }
}
