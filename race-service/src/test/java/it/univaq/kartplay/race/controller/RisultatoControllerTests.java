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

/** Verifica l'inserimento e la correzione dei tempi di gara su MySQL (UE-17). */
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

    private GaraBooking garaFutura(long garaId) {
        Instant inizio = Instant.now().plusSeconds(3600);
        return new GaraBooking(garaId, "Coppa Futura", 1L, "Circuito Nord", true,
                inizio, inizio.plusSeconds(1800), 10);
    }

    private void inserisciGaraRiferimento(long garaId, boolean pubblicata) {
        jdbcTemplate.update(
                "INSERT INTO gara_riferimento (gara_id, data_pubblicazione_risultati) VALUES (?, ?)",
                garaId,
                pubblicata ? java.sql.Timestamp.from(Instant.now()) : null);
    }

    private Long inserisciIscrizione(long garaId, long utenteId, String stato) {
        jdbcTemplate.update("""
                INSERT INTO iscrizione (gara_id, utente_id, stato, data_creazione, data_modifica)
                VALUES (?, ?, ?, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6))
                """, garaId, utenteId, stato);
        return jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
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

    @Test
    void gestoreInserisceECorreggeTempo() throws Exception {
        long garaId = 10L;
        when(bookingServiceClient.gare(null, null, null)).thenReturn(List.of(garaConclusa(garaId)));
        inserisciGaraRiferimento(garaId, false);
        Long iscrizioneId = inserisciIscrizione(garaId, 2L, "CONFERMATA");

        inviaTempo(garaId, iscrizioneId, GESTORE, "{\"tempoMiglioreMs\": 75432}")
                .andExpect(status().isCreated());

        Long salvato = jdbcTemplate.queryForObject(
                "SELECT tempo_migliore_ms FROM risultato WHERE iscrizione_id = ?", Long.class, iscrizioneId);
        assertThat(salvato).isEqualTo(75432L);

        inviaTempo(garaId, iscrizioneId, GESTORE, "{\"tempoMiglioreMs\": 74100}")
                .andExpect(status().isOk());

        Long aggiornato = jdbcTemplate.queryForObject(
                "SELECT tempo_migliore_ms FROM risultato WHERE iscrizione_id = ?", Long.class, iscrizioneId);
        assertThat(aggiornato).isEqualTo(74100L);
    }

    @Test
    void rifiutaTempoNonValido() throws Exception {
        inviaTempo(10L, 1L, GESTORE, "{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codice").value("RICHIESTA_NON_VALIDA"));
        inviaTempo(10L, 1L, GESTORE, "{\"tempoMiglioreMs\": 0}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codice").value("RICHIESTA_NON_VALIDA"));
        inviaTempo(10L, 1L, GESTORE, "{\"tempoMiglioreMs\": -50}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codice").value("RICHIESTA_NON_VALIDA"));
        inviaTempo(10L, 1L, GESTORE, "{\"tempoMiglioreMs\": 4294967296}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codice").value("RICHIESTA_NON_VALIDA"));
    }

    @Test
    void soloIlGestorePuoRegistrareTempi() throws Exception {
        inviaTempo(10L, 1L, null, "{\"tempoMiglioreMs\": 75000}")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.codice").value("NON_AUTENTICATO"));
        inviaTempo(10L, 1L, CLIENTE, "{\"tempoMiglioreMs\": 75000}")
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codice").value("NON_AUTORIZZATO"));
    }

    @Test
    void rifiutaIscrizioneNonAppartenenteAllaGara() throws Exception {
        when(bookingServiceClient.gare(null, null, null))
                .thenReturn(List.of(garaConclusa(10L), garaConclusa(20L)));
        inserisciGaraRiferimento(10L, false);
        inserisciGaraRiferimento(20L, false);
        Long iscrizioneGara10 = inserisciIscrizione(10L, 2L, "CONFERMATA");

        inviaTempo(20L, iscrizioneGara10, GESTORE, "{\"tempoMiglioreMs\": 75000}")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codice").value("RISORSA_NON_TROVATA"));

        inviaTempo(999L, iscrizioneGara10, GESTORE, "{\"tempoMiglioreMs\": 75000}")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codice").value("GARA_NON_TROVATA"));
    }

    @Test
    void rifiutaGaraNonTerminataIscrizioneAnnullataORisultatiPubblicati() throws Exception {
        when(bookingServiceClient.gare(null, null, null))
                .thenReturn(List.of(garaFutura(30L), garaConclusa(40L), garaConclusa(50L)));

        // Gara non terminata -> 409 GARA_NON_TERMINATA
        inviaTempo(30L, 1L, GESTORE, "{\"tempoMiglioreMs\": 75000}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codice").value("GARA_NON_TERMINATA"));

        // Iscrizione annullata -> 409 ISCRIZIONE_NON_CONFERMATA
        inserisciGaraRiferimento(40L, false);
        Long annullata = inserisciIscrizione(40L, 2L, "ANNULLATA");
        inviaTempo(40L, annullata, GESTORE, "{\"tempoMiglioreMs\": 75000}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codice").value("ISCRIZIONE_NON_CONFERMATA"));

        // Risultati già pubblicati -> 409 RISULTATI_GIA_PUBBLICATI
        inserisciGaraRiferimento(50L, true);
        Long confermata = inserisciIscrizione(50L, 2L, "CONFERMATA");
        inviaTempo(50L, confermata, GESTORE, "{\"tempoMiglioreMs\": 75000}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codice").value("RISULTATI_GIA_PUBBLICATI"));
    }
}
