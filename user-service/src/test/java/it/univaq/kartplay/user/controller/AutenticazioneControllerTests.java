package it.univaq.kartplay.user.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import it.univaq.kartplay.user.dto.AccessoRequest;
import it.univaq.kartplay.user.dto.AccessoResponse;
import it.univaq.kartplay.user.dto.RegistrazioneRequest;
import it.univaq.kartplay.user.repository.UtenteRepository;
import it.univaq.kartplay.user.service.AutenticazioneService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

/** Test HTTP sugli endpoint pubblici e interni di autenticazione tramite {@link MockMvc}. */
@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
    "kartplay.internal.booking-key=chiave-booking-test",
    "kartplay.internal.race-key=chiave-race-test",
    "kartplay.gestore.email=",
    "kartplay.gestore.password="
})
class AutenticazioneControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AutenticazioneService autenticazioneService;

    @Autowired
    private UtenteRepository utenteRepository;

    /** Svuota la tabella {@code utente} prima di ogni test. */
    @BeforeEach
    void pulisciUtenti() {
        utenteRepository.deleteAll();
    }

    /** Verifica che {@code POST /api/v1/autenticazione/registrazione} crei il cliente con {@code 201}. */
    @Test
    void registrazioneRestituisce201() throws Exception {
        String corpo = """
                {
                    "nome": "Mario",
                    "cognome": "Rossi",
                    "email": "mario.rossi@example.com",
                    "password": "Password123!"
                }
                """;

        mockMvc.perform(post("/api/v1/autenticazione/registrazione")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpo))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.utenteId").isNumber())
                .andExpect(jsonPath("$.nome").value("Mario"))
                .andExpect(jsonPath("$.cognome").value("Rossi"))
                .andExpect(jsonPath("$.email").value("mario.rossi@example.com"))
                .andExpect(jsonPath("$.ruolo").value("CLIENTE"));
    }

    /** Verifica che una registrazione con email già usata restituisca {@code 409 EMAIL_GIA_REGISTRATA}. */
    @Test
    void registrazioneDuplicataRestituisce409() throws Exception {
        autenticazioneService.registra(
                new RegistrazioneRequest("Mario", "Rossi", "mario.rossi@example.com", "Password123!"));

        String corpo = """
                {
                    "nome": "Luigi",
                    "cognome": "Verdi",
                    "email": "mario.rossi@example.com",
                    "password": "AltraPassword123!"
                }
                """;

        mockMvc.perform(post("/api/v1/autenticazione/registrazione")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpo))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codice").value("EMAIL_GIA_REGISTRATA"));
    }

    /** Verifica che una registrazione con dati non validi restituisca {@code 400 RICHIESTA_NON_VALIDA}. */
    @Test
    void registrazioneNonValidaRestituisce400() throws Exception {
        String corpo = """
                {
                    "nome": "Mario",
                    "cognome": "Rossi",
                    "email": "email-non-valida",
                    "password": "123"
                }
                """;

        mockMvc.perform(post("/api/v1/autenticazione/registrazione")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpo))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codice").value("RICHIESTA_NON_VALIDA"));
    }

    /**
     * Verifica che {@code POST /api/v1/autenticazione/accesso} restituisca {@code 200} con token
     * per credenziali corrette e {@code 401 NON_AUTENTICATO} per credenziali errate.
     */
    @Test
    void accessoValido200ECredenzialiErrate401() throws Exception {
        autenticazioneService.registra(
                new RegistrazioneRequest("Mario", "Rossi", "mario.rossi@example.com", "Password123!"));

        String corpoValido = """
                {
                    "email": "mario.rossi@example.com",
                    "password": "Password123!"
                }
                """;

        mockMvc.perform(post("/api/v1/autenticazione/accesso")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpoValido))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.utenteId").isNumber())
                .andExpect(jsonPath("$.ruolo").value("CLIENTE"))
                .andExpect(jsonPath("$.credenzialeAccesso").isNotEmpty())
                .andExpect(jsonPath("$.dataScadenza").isNotEmpty());

        String corpoErrato = """
                {
                    "email": "mario.rossi@example.com",
                    "password": "PasswordSbagliata!"
                }
                """;

        mockMvc.perform(post("/api/v1/autenticazione/accesso")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpoErrato))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.codice").value("NON_AUTENTICATO"));
    }

    /**
     * Verifica che {@code POST /api/v1/interno/autenticazione/verifica} rifiuti chiamate senza
     * chiave tecnica valida ({@code 401 SERVIZIO_NON_AUTENTICATO}) e accetti un token valido ({@code 200}).
     */
    @Test
    void verificaInternaRichiedeChiaveServizioEVerificaToken() throws Exception {
        AccessoResponse sessione = registraEAccedi();
        String corpo = """
                { "credenziale": "%s" }
                """.formatted(sessione.credenzialeAccesso());

        // Senza chiave tecnica -> 401 SERVIZIO_NON_AUTENTICATO
        mockMvc.perform(post("/api/v1/interno/autenticazione/verifica")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpo))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.codice").value("SERVIZIO_NON_AUTENTICATO"));

        // Con chiave tecnica errata -> 401 SERVIZIO_NON_AUTENTICATO
        mockMvc.perform(post("/api/v1/interno/autenticazione/verifica")
                        .header("X-Credenziale-Servizio", "chiave-errata")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpo))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.codice").value("SERVIZIO_NON_AUTENTICATO"));

        // Con chiave tecnica valida di Booking -> 200 OK
        mockMvc.perform(post("/api/v1/interno/autenticazione/verifica")
                        .header("X-Credenziale-Servizio", "chiave-booking-test")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpo))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.utenteId").value(sessione.utenteId()))
                .andExpect(jsonPath("$.ruolo").value("CLIENTE"))
                .andExpect(jsonPath("$.dataScadenza").isNotEmpty());
    }

    /**
     * Verifica che {@code POST /api/v1/autenticazione/uscita} rifiuti richieste senza token
     * ({@code 401}), revocchi un token valido ({@code 204}) e faccia fallire la verifica successiva.
     */
    @Test
    void uscitaRestituisce204EInvalidaIlToken() throws Exception {
        AccessoResponse sessione = registraEAccedi();

        // Senza intestazione Authorization -> 401
        mockMvc.perform(post("/api/v1/autenticazione/uscita"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.codice").value("NON_AUTENTICATO"));

        // Logout con token Bearer valido -> 204 No Content
        mockMvc.perform(post("/api/v1/autenticazione/uscita")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + sessione.credenzialeAccesso()))
                .andExpect(status().isNoContent());

        // Dopo il logout il token non è più valido -> 401 NON_AUTENTICATO
        String corpoVerifica = """
                { "credenziale": "%s" }
                """.formatted(sessione.credenzialeAccesso());

        mockMvc.perform(post("/api/v1/interno/autenticazione/verifica")
                        .header("X-Credenziale-Servizio", "chiave-race-test")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpoVerifica))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.codice").value("NON_AUTENTICATO"));
    }

    /** Verifica che gli endpoint applicativi non configurati siano negati da Spring Security ({@code 403}). */
    @Test
    void endpointNonConfiguratoVieneNegato() throws Exception {
        mockMvc.perform(get("/api/v1/non-configurato"))
                .andExpect(status().isForbidden());
    }

    private AccessoResponse registraEAccedi() {
        autenticazioneService.registra(
                new RegistrazioneRequest("Mario", "Rossi", "mario.rossi@example.com", "Password123!"));
        return autenticazioneService.accedi(
                new AccessoRequest("mario.rossi@example.com", "Password123!"));
    }
}
