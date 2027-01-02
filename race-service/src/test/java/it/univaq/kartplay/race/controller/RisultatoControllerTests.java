package it.univaq.kartplay.race.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import it.univaq.kartplay.race.client.BookingServiceClient;
import it.univaq.kartplay.race.client.GaraBooking;
import it.univaq.kartplay.race.client.SessioneUtente;
import it.univaq.kartplay.race.client.UserServiceClient;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

/** Verifica HTTP, permessi e salvataggio su MySQL per la registrazione dei tempi (UE-18). */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class RisultatoControllerTests {

    private static final String GESTORE = "Bearer token-gestore";
    private static final String CLIENTE = "Bearer token-cliente";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @MockitoBean
    private UserServiceClient userServiceClient;

    @MockitoBean
    private BookingServiceClient bookingServiceClient;

    @BeforeEach
    void preparaUtenti() {
        when(userServiceClient.verificaSessione("token-gestore"))
                .thenReturn(new SessioneUtente(1L, "GESTORE"));
        when(userServiceClient.verificaSessione("token-cliente"))
                .thenReturn(new SessioneUtente(2L, "CLIENTE"));
    }

    private GaraBooking garaConclusa(long garaId) {
        Instant inizio = Instant.now().minusSeconds(7200);
        return new GaraBooking(garaId, "Coppa Estiva", 1L, "Circuito Nord", true,
                inizio, inizio.plusSeconds(1800), 10);
    }

    private ResultActions inviaTempo(long garaId, long iscrizioneId, String token, String json) throws Exception {
        var richiesta = put("/api/v1/gare/{garaId}/iscrizioni/{iscrizioneId}/risultato", garaId, iscrizioneId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json);
        if (token != null) {
            richiesta.header(HttpHeaders.AUTHORIZATION, token);
        }
        return mockMvc.perform(richiesta);
    }

    /** Verifica il flusso reale su MySQL: 201 al primo inserimento e 200 alla correzione. */
    @Test
    void gestoreInserisceECorreggeTempoSuDatabase() throws Exception {
        long garaId = 10L;
        when(bookingServiceClient.gare(null, null, null)).thenReturn(List.of(garaConclusa(garaId)));
        jdbcTemplate.update("INSERT INTO gara_riferimento (gara_id, data_pubblicazione_risultati) VALUES (?, NULL)", garaId);
        jdbcTemplate.update("""
                INSERT INTO iscrizione (gara_id, utente_id, stato, data_creazione, data_modifica)
                VALUES (?, 2, 'CONFERMATA', UTC_TIMESTAMP(6), UTC_TIMESTAMP(6))
                """, garaId);
        Long iscrizioneId = jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);

        inviaTempo(garaId, iscrizioneId, GESTORE, "{\"tempoMiglioreMs\": 75432}")
                .andExpect(status().isCreated());
        inviaTempo(garaId, iscrizioneId, GESTORE, "{\"tempoMiglioreMs\": 74100}")
                .andExpect(status().isOk());

        Long tempoSalvato = jdbcTemplate.queryForObject(
                "SELECT tempo_migliore_ms FROM risultato WHERE iscrizione_id = ?", Long.class, iscrizioneId);
        assertThat(tempoSalvato).isEqualTo(74100L);
    }

    /** Verifica permessi (401/403), validazione input (400), gara inesistente (404) e pubblicazione (409). */
    @Test
    void controllaPermessiEErroriHttp() throws Exception {
        inviaTempo(10L, 1L, null, "{\"tempoMiglioreMs\": 75000}")
                .andExpect(status().isUnauthorized());
        inviaTempo(10L, 1L, CLIENTE, "{\"tempoMiglioreMs\": 75000}")
                .andExpect(status().isForbidden());
        inviaTempo(10L, 1L, GESTORE, "{\"tempoMiglioreMs\": 0}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codice").value("RICHIESTA_NON_VALIDA"));
        inviaTempo(10L, 1L, GESTORE, "{\"tempoMiglioreMs\": 75432.89}")
                .andExpect(status().isBadRequest());

        when(bookingServiceClient.gare(null, null, null)).thenReturn(List.of(garaConclusa(50L)));
        inviaTempo(999L, 1L, GESTORE, "{\"tempoMiglioreMs\": 75000}")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codice").value("GARA_NON_TROVATA"));

        jdbcTemplate.update("INSERT INTO gara_riferimento (gara_id, data_pubblicazione_risultati) VALUES (?, ?)",
                50L, Timestamp.from(Instant.now()));
        inviaTempo(50L, 1L, GESTORE, "{\"tempoMiglioreMs\": 75000}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codice").value("RISULTATI_GIA_PUBBLICATI"));
    }
}
