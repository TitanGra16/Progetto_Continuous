package it.univaq.kartplay.race.controller;

import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import it.univaq.kartplay.race.client.BookingServiceClient;
import it.univaq.kartplay.race.client.GaraBooking;
import it.univaq.kartplay.race.client.SessioneUtente;
import it.univaq.kartplay.race.client.UserServiceClient;
import it.univaq.kartplay.race.client.UserServiceClient.NomePubblico;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

/** Verifica consultazione, ordinamento, pubblicazione e permessi della classifica (UE-20). */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ClassificaControllerTests {

    private static final String CLIENTE = "Bearer token-cliente";
    private static final String GESTORE = "Bearer token-gestore";
    private static final List<Long> UTENTI_ID = List.of(101L, 102L, 103L, 104L);
    private static final long[] TEMPI_MS = {70000L, 72000L, 72000L, 80000L};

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
        when(userServiceClient.verificaSessione("token-cliente"))
                .thenReturn(new SessioneUtente(2L, "CLIENTE"));
        when(userServiceClient.verificaSessione("token-gestore"))
                .thenReturn(new SessioneUtente(1L, "GESTORE"));
    }

    private GaraBooking garaConclusa(long garaId) {
        Instant inizio = Instant.now().minusSeconds(7200);
        return new GaraBooking(garaId, "Coppa Estiva", 1L, "Circuito Nord", true,
                inizio, inizio.plusSeconds(1800), 10);
    }

    private GaraBooking garaFutura(long garaId) {
        Instant inizio = Instant.now().plusSeconds(3600);
        return new GaraBooking(garaId, "Coppa Estiva", 1L, "Circuito Nord", true,
                inizio, inizio.plusSeconds(1800), 10);
    }

    private ResultActions inviaClassifica(long garaId, String token) throws Exception {
        var richiesta = get("/api/v1/gare/{garaId}/classifica", garaId);
        if (token != null) {
            richiesta.header(HttpHeaders.AUTHORIZATION, token);
        }
        return mockMvc.perform(richiesta);
    }

    private void preparaClassifica(long garaId, boolean pubblicata) {
        when(bookingServiceClient.gare(null, null, null))
                .thenReturn(List.of(garaConclusa(garaId)));

        Timestamp dataPubblicazione = pubblicata ? Timestamp.from(Instant.now()) : null;
        jdbcTemplate.update(
                "INSERT INTO gara_riferimento (gara_id, data_pubblicazione_risultati) VALUES (?, ?)",
                garaId, dataPubblicazione);

        for (int indice = 0; indice < UTENTI_ID.size(); indice++) {
            jdbcTemplate.update("""
                    INSERT INTO iscrizione (gara_id, utente_id, stato, data_creazione, data_modifica)
                    VALUES (?, ?, 'CONFERMATA', UTC_TIMESTAMP(6), UTC_TIMESTAMP(6))
                    """, garaId, UTENTI_ID.get(indice));
            Long iscrizioneId = jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
            jdbcTemplate.update("""
                    INSERT INTO risultato (iscrizione_id, tempo_migliore_ms, data_creazione, data_modifica)
                    VALUES (?, ?, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6))
                    """, iscrizioneId, TEMPI_MS[indice]);
        }

        when(userServiceClient.nomiPubblici(anyList())).thenReturn(Map.of(
                101L, new NomePubblico(101L, "Ada", "Verdi"),
                102L, new NomePubblico(102L, "Bruno", "Rossi"),
                103L, new NomePubblico(103L, "Carla", "Bianchi"),
                104L, new NomePubblico(104L, "Dario", "Neri")));
    }

    @Test
    void clienteConsultaClassificaOrdinataConPosizioniCondivise() throws Exception {
        long garaId = 10L;
        preparaClassifica(garaId, true);

        inviaClassifica(garaId, CLIENTE)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.garaId").value(garaId))
                .andExpect(jsonPath("$.risultatiPubblicati").value(true))
                .andExpect(jsonPath("$.partecipanti.length()").value(4))
                .andExpect(jsonPath("$.partecipanti[0].nome").value("Ada"))
                .andExpect(jsonPath("$.partecipanti[0].cognome").value("Verdi"))
                .andExpect(jsonPath("$.partecipanti[0].tempoMiglioreMs").value(70000))
                .andExpect(jsonPath("$.partecipanti[0].posizione").value(1))
                .andExpect(jsonPath("$.partecipanti[1].tempoMiglioreMs").value(72000))
                .andExpect(jsonPath("$.partecipanti[1].posizione").value(2))
                .andExpect(jsonPath("$.partecipanti[2].tempoMiglioreMs").value(72000))
                .andExpect(jsonPath("$.partecipanti[2].posizione").value(2))
                .andExpect(jsonPath("$.partecipanti[3].tempoMiglioreMs").value(80000))
                .andExpect(jsonPath("$.partecipanti[3].posizione").value(4));
    }

    @Test
    void classificaSenzaPubblicazioneNonMostraTempiNePosizioni() throws Exception {
        long garaId = 11L;
        preparaClassifica(garaId, false);

        inviaClassifica(garaId, CLIENTE)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.risultatiPubblicati").value(false))
                .andExpect(jsonPath("$.partecipanti.length()").value(4))
                .andExpect(jsonPath("$.partecipanti[0].tempoMiglioreMs").value(nullValue()))
                .andExpect(jsonPath("$.partecipanti[0].posizione").value(nullValue()))
                .andExpect(jsonPath("$.partecipanti[1].tempoMiglioreMs").value(nullValue()))
                .andExpect(jsonPath("$.partecipanti[1].posizione").value(nullValue()))
                .andExpect(jsonPath("$.partecipanti[2].tempoMiglioreMs").value(nullValue()))
                .andExpect(jsonPath("$.partecipanti[2].posizione").value(nullValue()))
                .andExpect(jsonPath("$.partecipanti[3].tempoMiglioreMs").value(nullValue()))
                .andExpect(jsonPath("$.partecipanti[3].posizione").value(nullValue()));
    }

    @Test
    void classificaRichiedeClienteAutenticato() throws Exception {
        inviaClassifica(10L, null).andExpect(status().isUnauthorized());
        inviaClassifica(10L, GESTORE).andExpect(status().isForbidden());
    }

    @Test
    void rifiutaGaraInesistenteONonTerminata() throws Exception {
        when(bookingServiceClient.gare(null, null, null))
                .thenReturn(List.of(garaConclusa(50L), garaFutura(51L)));

        inviaClassifica(999L, CLIENTE)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codice").value("GARA_NON_TROVATA"));
        inviaClassifica(51L, CLIENTE)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codice").value("GARA_NON_TERMINATA"));
    }
}
