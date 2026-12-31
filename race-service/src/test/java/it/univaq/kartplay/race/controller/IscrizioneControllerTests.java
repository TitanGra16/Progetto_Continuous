package it.univaq.kartplay.race.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import it.univaq.kartplay.race.client.BookingServiceClient;
import it.univaq.kartplay.race.client.GaraBooking;
import it.univaq.kartplay.race.client.SessioneUtente;
import it.univaq.kartplay.race.client.UserServiceClient;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/** Test di integrazione per l'iscrizione a una gara su MySQL (UE-14). */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class IscrizioneControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @MockitoBean
    private UserServiceClient userServiceClient;

    @MockitoBean
    private BookingServiceClient bookingServiceClient;

    @BeforeEach
    void preparaMock() {
        when(userServiceClient.verificaSessione("token-cliente"))
                .thenReturn(new SessioneUtente(2L, "CLIENTE"));
        when(userServiceClient.verificaSessione("token-gestore"))
                .thenReturn(new SessioneUtente(1L, "GESTORE"));

        Instant inizio = Instant.now().plus(1, ChronoUnit.DAYS);
        GaraBooking gara = new GaraBooking(
                10L, "Gran Premio", 1L, "Circuito Nord", true,
                inizio, inizio.plus(45, ChronoUnit.MINUTES), 8);
        when(bookingServiceClient.gare(null, null, null)).thenReturn(List.of(gara));
    }

    private long inserisciIscrizione(String stato) {
        jdbcTemplate.update("INSERT INTO gara_riferimento (gara_id) VALUES (10)");
        jdbcTemplate.update("""
                INSERT INTO iscrizione (gara_id, utente_id, stato, data_creazione, data_modifica)
                VALUES (10, 2, ?, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6))
                """, stato);
        return jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    @Test
    void clienteSiIscriveAGaraDisponibile() throws Exception {
        mockMvc.perform(post("/api/v1/gare/10/iscrizioni")
                        .header("Authorization", "Bearer token-cliente"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.garaId").value(10))
                .andExpect(jsonPath("$.stato").value("CONFERMATA"))
                .andExpect(jsonPath("$.iscrizioneId").isNumber());

        String stato = jdbcTemplate.queryForObject(
                "SELECT stato FROM iscrizione WHERE gara_id = 10 AND utente_id = 2",
                String.class);
        assertThat(stato).isEqualTo("CONFERMATA");
    }

    @Test
    void rifiutaIscrizioneDuplicata() throws Exception {
        inserisciIscrizione("CONFERMATA");

        mockMvc.perform(post("/api/v1/gare/10/iscrizioni")
                        .header("Authorization", "Bearer token-cliente"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codice").value("ISCRIZIONE_ATTIVA_ESISTENTE"));

        Integer righe = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM iscrizione WHERE gara_id = 10 AND utente_id = 2",
                Integer.class);
        assertThat(righe).isEqualTo(1);
    }

    @Test
    void riattivaIscrizioneAnnullata() throws Exception {
        long iscrizioneId = inserisciIscrizione("ANNULLATA");

        mockMvc.perform(post("/api/v1/gare/10/iscrizioni")
                        .header("Authorization", "Bearer token-cliente"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.iscrizioneId").value(iscrizioneId))
                .andExpect(jsonPath("$.garaId").value(10))
                .andExpect(jsonPath("$.stato").value("CONFERMATA"));

        String stato = jdbcTemplate.queryForObject(
                "SELECT stato FROM iscrizione WHERE iscrizione_id = ?",
                String.class, iscrizioneId);
        assertThat(stato).isEqualTo("CONFERMATA");
    }

    @Test
    void verificaPermessiIscrizione() throws Exception {
        mockMvc.perform(post("/api/v1/gare/10/iscrizioni"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/v1/gare/10/iscrizioni")
                        .header("Authorization", "Bearer token-gestore"))
                .andExpect(status().isForbidden());
    }
}
