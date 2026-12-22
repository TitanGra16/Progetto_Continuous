package it.univaq.kartplay.user.config;

import it.univaq.kartplay.user.datamodel.Ruolo;
import it.univaq.kartplay.user.datamodel.Utente;
import it.univaq.kartplay.user.repository.UtenteRepository;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Inizializzatore eseguito all'avvio dello User Service per predisporre l'account
 * {@link Ruolo#GESTORE} tramite variabili d'ambiente ({@code GESTORE_EMAIL},
 * {@code GESTORE_PASSWORD}, {@code GESTORE_NOME}, {@code GESTORE_COGNOME}).
 *
 * <p>Se le variabili non sono valorizzate non esegue alcuna operazione. Se l'account
 * gestore esiste già, l'avvio prosegue in modo idempotente; se l'email appartiene già
 * a un {@link Ruolo#CLIENTE}, blocca l'avvio per evitare sovrascritture o promozioni
 * indesiderate di privilegi.
 */
@Component
public class GestoreInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(GestoreInitializer.class);

    private final UtenteRepository utenteRepository;
    private final PasswordEncoder passwordEncoder;
    private final String gestoreEmail;
    private final String gestorePassword;
    private final String gestoreNome;
    private final String gestoreCognome;

    /**
     * Crea l'inizializzatore del gestore con repository, codificatore BCrypt e
     * credenziali lette dalla configurazione esterna.
     *
     * @param utenteRepository repository degli utenti
     * @param passwordEncoder codificatore BCrypt per l'hashing della password
     * @param gestoreEmail email configurata per il gestore (da {@code GESTORE_EMAIL})
     * @param gestorePassword password in chiaro del gestore (da {@code GESTORE_PASSWORD})
     * @param gestoreNome nome del gestore (da {@code GESTORE_NOME}, predefinito {@code Gestore})
     * @param gestoreCognome cognome del gestore (da {@code GESTORE_COGNOME}, predefinito {@code KartPlay})
     */
    public GestoreInitializer(
            UtenteRepository utenteRepository,
            PasswordEncoder passwordEncoder,
            @Value("${kartplay.gestore.email:}") String gestoreEmail,
            @Value("${kartplay.gestore.password:}") String gestorePassword,
            @Value("${kartplay.gestore.nome:Gestore}") String gestoreNome,
            @Value("${kartplay.gestore.cognome:KartPlay}") String gestoreCognome) {
        this.utenteRepository = utenteRepository;
        this.passwordEncoder = passwordEncoder;
        this.gestoreEmail = gestoreEmail;
        this.gestorePassword = gestorePassword;
        this.gestoreNome = gestoreNome;
        this.gestoreCognome = gestoreCognome;
    }

    /**
     * Verifica e, se assente, crea l'account {@link Ruolo#GESTORE} all'avvio dell'applicazione.
     *
     * @param args argomenti di avvio dell'applicazione
     * @throws IllegalStateException se la password supera i 72 byte UTF-8 o se l'email
     *         configurata appartiene già a un account non gestore
     */
    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (gestoreEmail == null || gestoreEmail.isBlank()
                || gestorePassword == null || gestorePassword.isBlank()) {
            return;
        }

        if (gestorePassword.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalStateException("La password del gestore supera il limite BCrypt di 72 byte");
        }

        String email = gestoreEmail.strip().toLowerCase(Locale.ROOT);
        Optional<Utente> esistente = utenteRepository.findByEmail(email);

        if (esistente.isPresent()) {
            if (esistente.get().getRuolo() != Ruolo.GESTORE) {
                throw new IllegalStateException(
                        "L'email configurata per il gestore appartiene già a un cliente");
            }
            return;
        }

        String nome = (gestoreNome == null || gestoreNome.isBlank()) ? "Gestore" : gestoreNome.strip();
        String cognome = (gestoreCognome == null || gestoreCognome.isBlank()) ? "KartPlay" : gestoreCognome.strip();
        String hashPassword = passwordEncoder.encode(gestorePassword);

        Utente gestore = new Utente(nome, cognome, email, hashPassword, Ruolo.GESTORE);
        utenteRepository.save(gestore);
        log.info("Account gestore inizializzato per {}", email);
    }
}
