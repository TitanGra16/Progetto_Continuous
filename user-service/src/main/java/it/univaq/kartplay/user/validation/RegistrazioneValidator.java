package it.univaq.kartplay.user.validation;

import it.univaq.kartplay.user.dto.RegistrazioneRequest;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/**
 * Classe di utilità per la validazione e la normalizzazione dei dati di registrazione utente.
 */
public class RegistrazioneValidator {

    private RegistrazioneValidator() {
    }

    /**
     * Valida i campi della richiesta di registrazione e restituisce una nuova istanza
     * con i valori normalizzati.
     *
     * <p>Regole applicate:
     * <ul>
     *   <li>{@code nome} e {@code cognome}: obbligatori, privati degli spazi esterni, massimo 100 caratteri;</li>
     *   <li>{@code email}: obbligatoria, privata degli spazi esterni, convertita in minuscolo,
     *       massimo 254 caratteri e con formato valido;</li>
     *   <li>{@code password}: obbligatoria, almeno 8 caratteri e al massimo 72 byte UTF-8
     *       (limite dell'algoritmo BCrypt).</li>
     * </ul>
     *
     * @param richiesta dati grezzi di registrazione ricevuti dal client
     * @return nuova {@link RegistrazioneRequest} contenente i dati validati e normalizzati
     * @throws IllegalArgumentException se la richiesta è {@code null} o uno dei campi non rispetta i vincoli
     */
    public static RegistrazioneRequest valida(RegistrazioneRequest richiesta) {

        if (richiesta == null) {
            throw new IllegalArgumentException("Richiesta mancante");
        }

        if (richiesta.nome() == null || richiesta.nome().isBlank()) {
            throw new IllegalArgumentException("Nome obbligatorio");
        }

        if (richiesta.cognome() == null || richiesta.cognome().isBlank()) {
            throw new IllegalArgumentException("Cognome obbligatorio");
        }

        String nome = richiesta.nome().strip();
        String cognome = richiesta.cognome().strip();

        if (nome.length() > 100 || cognome.length() > 100) {
            throw new IllegalArgumentException("Nome o cognome troppo lungo");
        }

        if (richiesta.email() == null || richiesta.email().isBlank()) {
            throw new IllegalArgumentException("Email obbligatoria");
        }

        String email = richiesta.email().strip().toLowerCase(Locale.ROOT);

        if (email.length() > 254 || !email.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+")) {
            throw new IllegalArgumentException("Email non valida");
        }

        String password = richiesta.password();

        if (password == null || password.isBlank() || password.length() < 8) {
            throw new IllegalArgumentException("Password non valida");
        }

        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalArgumentException("Password troppo lunga");
        }

        return new RegistrazioneRequest(nome, cognome, email, password);
    }
}