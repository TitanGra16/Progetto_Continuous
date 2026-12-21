package it.univaq.kartplay.user.validation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import it.univaq.kartplay.user.dto.RegistrazioneRequest;
import org.junit.jupiter.api.Test;

/** Test unitari per {@link RegistrazioneValidator}. */
class RegistrazioneValidatorTests {

    /**
     * Verifica che una richiesta valida venga accettata e normalizzata
     * (spazi rimossi da nome, cognome ed email; email in minuscolo).
     */
    @Test
    void richiestaValidaVieneNormalizzata() {
        RegistrazioneRequest richiesta = new RegistrazioneRequest(
                "  Mario  ", "  Rossi ", "  Mario.Rossi@Example.COM  ", "Password123!");

        RegistrazioneRequest risultato = RegistrazioneValidator.valida(richiesta);

        assertEquals("Mario", risultato.nome());
        assertEquals("Rossi", risultato.cognome());
        assertEquals("mario.rossi@example.com", risultato.email());
        assertEquals("Password123!", risultato.password());
    }

    /** Verifica che una richiesta {@code null} venga rifiutata. */
    @Test
    void richiestaNullaRifiutata() {
        verificaErrore(null, "Richiesta mancante");
    }

    /** Verifica che un nome mancante, vuoto o oltre 100 caratteri venga rifiutato. */
    @Test
    void nomeNonValidoRifiutato() {
        verificaErrore(nuovaRichiesta(null, "Rossi", "mario@example.com", "Password123!"), "Nome obbligatorio");
        verificaErrore(nuovaRichiesta("   ", "Rossi", "mario@example.com", "Password123!"), "Nome obbligatorio");
        verificaErrore(nuovaRichiesta("a".repeat(101), "Rossi", "mario@example.com", "Password123!"),
                "Nome o cognome troppo lungo");
    }

    /** Verifica che un cognome mancante, vuoto o oltre 100 caratteri venga rifiutato. */
    @Test
    void cognomeNonValidoRifiutato() {
        verificaErrore(nuovaRichiesta("Mario", null, "mario@example.com", "Password123!"), "Cognome obbligatorio");
        verificaErrore(nuovaRichiesta("Mario", "   ", "mario@example.com", "Password123!"), "Cognome obbligatorio");
        verificaErrore(nuovaRichiesta("Mario", "a".repeat(101), "mario@example.com", "Password123!"),
                "Nome o cognome troppo lungo");
    }

    /** Verifica che un'email mancante, malformata o oltre 254 caratteri venga rifiutata. */
    @Test
    void emailNonValidaRifiutata() {
        verificaErrore(nuovaRichiesta("Mario", "Rossi", null, "Password123!"), "Email obbligatoria");
        verificaErrore(nuovaRichiesta("Mario", "Rossi", "   ", "Password123!"), "Email obbligatoria");
        verificaErrore(nuovaRichiesta("Mario", "Rossi", "senza-chiocciola.it", "Password123!"), "Email non valida");
        verificaErrore(nuovaRichiesta("Mario", "Rossi", "utente@dominio", "Password123!"), "Email non valida");
        verificaErrore(nuovaRichiesta("Mario", "Rossi", "a".repeat(245) + "@example.it", "Password123!"),
                "Email non valida");
    }

    /** Verifica che una password mancante, corta (< 8 caratteri) o oltre 72 byte UTF-8 venga rifiutata. */
    @Test
    void passwordNonValidaRifiutata() {
        verificaErrore(nuovaRichiesta("Mario", "Rossi", "mario@example.com", null), "Password non valida");
        verificaErrore(nuovaRichiesta("Mario", "Rossi", "mario@example.com", "        "), "Password non valida");
        verificaErrore(nuovaRichiesta("Mario", "Rossi", "mario@example.com", "1234567"), "Password non valida");
        // 37 caratteri 'à' occupano 74 byte in UTF-8 (limite BCrypt: 72 byte).
        verificaErrore(nuovaRichiesta("Mario", "Rossi", "mario@example.com", "à".repeat(37)),
                "Password troppo lunga");
    }

    private RegistrazioneRequest nuovaRichiesta(String nome, String cognome, String email, String password) {
        return new RegistrazioneRequest(nome, cognome, email, password);
    }

    private void verificaErrore(RegistrazioneRequest richiesta, String messaggioAtteso) {
        IllegalArgumentException errore = assertThrows(
                IllegalArgumentException.class,
                () -> RegistrazioneValidator.valida(richiesta)
        );
        assertEquals(messaggioAtteso, errore.getMessage());
    }
}
