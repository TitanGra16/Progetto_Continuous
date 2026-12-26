package it.univaq.kartplay.user.validation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import it.univaq.kartplay.user.dto.RegistrazioneRequest;
import org.junit.jupiter.api.Test;

/** Test unitari per {@link RegistrazioneValidator}. */
class RegistrazioneValidatorTests {

    /** Verifica che una richiesta valida venga accettata e normalizzata. */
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

    /** Verifica il rifiuto di richiesta nulla, campi vuoti ed email malformate. */
    @Test
    void campiObbligatoriEEmailNonValidi() {
        assertThrows(IllegalArgumentException.class, () -> RegistrazioneValidator.valida(null));
        assertThrows(IllegalArgumentException.class, () -> RegistrazioneValidator.valida(
                new RegistrazioneRequest("   ", "Rossi", "mario@example.com", "Password123!")));
        assertThrows(IllegalArgumentException.class, () -> RegistrazioneValidator.valida(
                new RegistrazioneRequest("Mario", "", "mario@example.com", "Password123!")));
        assertThrows(IllegalArgumentException.class, () -> RegistrazioneValidator.valida(
                new RegistrazioneRequest("Mario", "Rossi", "email-non-valida", "Password123!")));
    }

    /** Verifica i limiti di lunghezza su nome, email e password (min 8 caratteri, max 72 byte UTF-8). */
    @Test
    void limitiLunghezzaEPassword() {
        assertThrows(IllegalArgumentException.class, () -> RegistrazioneValidator.valida(
                new RegistrazioneRequest("a".repeat(101), "Rossi", "mario@example.com", "Password123!")));
        assertThrows(IllegalArgumentException.class, () -> RegistrazioneValidator.valida(
                new RegistrazioneRequest("Mario", "Rossi", "a".repeat(245) + "@example.it", "Password123!")));
        assertThrows(IllegalArgumentException.class, () -> RegistrazioneValidator.valida(
                new RegistrazioneRequest("Mario", "Rossi", "mario@example.com", "1234567")));
        // 37 caratteri 'à' occupano 74 byte UTF-8 (limite BCrypt: 72 byte).
        assertThrows(IllegalArgumentException.class, () -> RegistrazioneValidator.valida(
                new RegistrazioneRequest("Mario", "Rossi", "mario@example.com", "à".repeat(37))));
    }
}
