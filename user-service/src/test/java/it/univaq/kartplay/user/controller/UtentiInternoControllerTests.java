package it.univaq.kartplay.user.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import it.univaq.kartplay.user.datamodel.Ruolo;
import it.univaq.kartplay.user.datamodel.Utente;
import it.univaq.kartplay.user.repository.UtenteRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/** Test HTTP per il recupero interno dei nomi pubblici degli utenti. */
@SpringBootTest
@AutoConfigureMockMvc
class UtentiInternoControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UtenteRepository utenteRepository;

    @BeforeEach
    void pulisciUtenti() {
        utenteRepository.deleteAll();
    }

    @Test
    void restituisceSoloNomiPubbliciConEntrambeLeChiaviAutorizzate() throws Exception {
        Utente primo = utenteRepository.save(
                new Utente("Mario", "Rossi", "mario@example.com", "hash", Ruolo.CLIENTE));
        Utente secondo = utenteRepository.save(
                new Utente("Luigi", "Verdi", "luigi@example.com", "hash", Ruolo.CLIENTE));
        String corpo = """
                {"utentiId": [%d, %d, %d]}
                """.formatted(secondo.getId(), primo.getId(), secondo.getId());

        for (String chiave : new String[] {"chiave-booking-test", "chiave-race-test"}) {
            mockMvc.perform(post("/api/v1/interno/utenti/nomi-pubblici")
                            .header("X-Credenziale-Servizio", chiave)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(corpo))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()").value(2))
                    .andExpect(jsonPath("$[0].utenteId").value(secondo.getId()))
                    .andExpect(jsonPath("$[0].nome").value("Luigi"))
                    .andExpect(jsonPath("$[0].cognome").value("Verdi"))
                    .andExpect(jsonPath("$[0].email").doesNotExist())
                    .andExpect(jsonPath("$[1].utenteId").value(primo.getId()));
        }
    }

    @Test
    void rifiutaRichiesteConChiaveAssenteONonValidaEInputErrati() throws Exception {
        String corpo = """
                {"utentiId": []}
                """;

        mockMvc.perform(post("/api/v1/interno/utenti/nomi-pubblici")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpo))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.codice").value("SERVIZIO_NON_AUTENTICATO"));

        mockMvc.perform(post("/api/v1/interno/utenti/nomi-pubblici")
                        .header("X-Credenziale-Servizio", "chiave-errata")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpo))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.codice").value("SERVIZIO_NON_AUTENTICATO"));

        mockMvc.perform(post("/api/v1/interno/utenti/nomi-pubblici")
                        .header("X-Credenziale-Servizio", "chiave-booking-test")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codice").value("RICHIESTA_NON_VALIDA"));

        mockMvc.perform(post("/api/v1/interno/utenti/nomi-pubblici")
                        .header("X-Credenziale-Servizio", "chiave-booking-test")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"utentiId\": [1, null]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codice").value("RICHIESTA_NON_VALIDA"));
    }
}
