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

/** Test HTTP sugli endpoint pubblici e interni di autenticazione. */
@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
    "kartplay.internal.booking-key=chiave-booking-test",
    "kartplay.internal.race-key=chiave-race-test"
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

    /** Verifica registrazione valida ({@code 201}), email duplicata ({@code 409}) e dati errati ({@code 400}). */
    @Test
    void registrazione() throws Exception {
        String corpo = """
                {"nome": "Mario", "cognome": "Rossi", "email": "mario.rossi@example.com", "password": "Password123!"}
                """;

        mockMvc.perform(post("/api/v1/autenticazione/registrazione")
                        .contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.utenteId").isNumber())
                .andExpect(jsonPath("$.ruolo").value("CLIENTE"));

        mockMvc.perform(post("/api/v1/autenticazione/registrazione")
                        .contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codice").value("EMAIL_GIA_REGISTRATA"));

        mockMvc.perform(post("/api/v1/autenticazione/registrazione")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\": \"Mario\", \"cognome\": \"Rossi\", \"email\": \"errata\", \"password\": \"123\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codice").value("RICHIESTA_NON_VALIDA"));
    }

    /** Verifica accesso con credenziali corrette ({@code 200}) ed errate ({@code 401}). */
    @Test
    void accesso() throws Exception {
        autenticazioneService.registra(
                new RegistrazioneRequest("Mario", "Rossi", "mario.rossi@example.com", "Password123!"));

        mockMvc.perform(post("/api/v1/autenticazione/accesso")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": \"mario.rossi@example.com\", \"password\": \"Password123!\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ruolo").value("CLIENTE"))
                .andExpect(jsonPath("$.credenzialeAccesso").isNotEmpty());

        mockMvc.perform(post("/api/v1/autenticazione/accesso")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": \"mario.rossi@example.com\", \"password\": \"Errata!\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.codice").value("NON_AUTENTICATO"));
    }

    /** Verifica che l'endpoint interno controlli {@code X-Credenziale-Servizio} e validi il token. */
    @Test
    void verificaInterna() throws Exception {
        AccessoResponse sessione = registraEAccedi();
        String corpo = "{\"credenziale\": \"" + sessione.credenzialeAccesso() + "\"}";

        mockMvc.perform(post("/api/v1/interno/autenticazione/verifica")
                        .header("X-Credenziale-Servizio", "chiave-errata")
                        .contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.codice").value("SERVIZIO_NON_AUTENTICATO"));

        mockMvc.perform(post("/api/v1/interno/autenticazione/verifica")
                        .header("X-Credenziale-Servizio", "chiave-booking-test")
                        .contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.utenteId").value(sessione.utenteId()))
                .andExpect(jsonPath("$.ruolo").value("CLIENTE"));
    }

    /** Verifica logout ({@code 204}), revoca del token e blocco degli endpoint non configurati ({@code 403}). */
    @Test
    void uscitaESicurezza() throws Exception {
        AccessoResponse sessione = registraEAccedi();

        mockMvc.perform(post("/api/v1/autenticazione/uscita"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/v1/autenticazione/uscita")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + sessione.credenzialeAccesso()))
                .andExpect(status().isNoContent());

        mockMvc.perform(post("/api/v1/interno/autenticazione/verifica")
                        .header("X-Credenziale-Servizio", "chiave-race-test")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"credenziale\": \"" + sessione.credenzialeAccesso() + "\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.codice").value("NON_AUTENTICATO"));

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
