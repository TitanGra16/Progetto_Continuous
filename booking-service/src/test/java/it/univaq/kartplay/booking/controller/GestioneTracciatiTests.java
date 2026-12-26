package it.univaq.kartplay.booking.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import it.univaq.kartplay.booking.client.SessioneUtente;
import it.univaq.kartplay.booking.client.UserServiceClient;
import it.univaq.kartplay.booking.exception.NonAutenticatoException;
import it.univaq.kartplay.booking.exception.ServizioNonDisponibileException;
import jakarta.persistence.EntityManager;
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
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

/** Verifica la gestione dei tracciati (UE-03) su un vero MySQL con User Service simulato. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class GestioneTracciatiTests {

    private static final String TRACCIATI = "/api/v1/tracciati";
    private static final String GESTORE = "Bearer token-gestore";
    private static final String CLIENTE = "Bearer token-cliente";
    private static final String DATI_VALIDI = """
            {"nome": " Pista Nuova ", "descrizione": "Veloce", "lunghezzaM": 900, "capienzaMassima": 10}
            """;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private EntityManager entityManager;

    @MockitoBean
    private UserServiceClient userServiceClient;

    @BeforeEach
    void preparaUtenti() {
        when(userServiceClient.verificaSessione("token-gestore")).thenReturn(new SessioneUtente(1L, "GESTORE"));
        when(userServiceClient.verificaSessione("token-cliente")).thenReturn(new SessioneUtente(2L, "CLIENTE"));
        when(userServiceClient.verificaSessione("token-scaduto")).thenThrow(new NonAutenticatoException());
        when(userServiceClient.verificaSessione("token-senza-risposta"))
                .thenThrow(new ServizioNonDisponibileException());
    }

    private Long inserisciTracciato(boolean attivo) {
        jdbcTemplate.update("""
                INSERT INTO tracciato (nome, descrizione, lunghezza_m, capienza_massima,
                                       attivo, data_creazione, data_modifica)
                VALUES ('Circuito', 'Descrizione', 1200, 12, ?, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6))
                """, attivo);
        return jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    private void inserisciAttivita(Long tracciatoId, String tipo, int minutiAllInizio, int posti) {
        jdbcTemplate.update("""
                INSERT INTO occupazione_tracciato (tracciato_id, tipo_occupazione, data_ora_inizio,
                                                   data_ora_fine, capienza_richiesta)
                VALUES (?, ?, UTC_TIMESTAMP(6) + INTERVAL ? MINUTE, UTC_TIMESTAMP(6) + INTERVAL ? MINUTE, ?)
                """, tracciatoId, tipo, minutiAllInizio, minutiAllInizio + 60, posti);
    }

    private ResultActions invia(MockHttpServletRequestBuilder richiesta, String utente, String corpo)
            throws Exception {
        return mockMvc.perform(richiesta
                .header(HttpHeaders.AUTHORIZATION, utente)
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpo));
    }

    private ResultActions disattiva(Long id) throws Exception {
        return mockMvc.perform(delete(TRACCIATI + "/" + id).header(HttpHeaders.AUTHORIZATION, GESTORE));
    }

    private boolean attivoNelDatabase(Long id) {
        entityManager.flush();
        return jdbcTemplate.queryForObject(
                "SELECT attivo FROM tracciato WHERE tracciato_id = ?", Boolean.class, id);
    }

    @Test
    void gestoreCreaTracciatoERifiutaDatiNonValidi() throws Exception {
        invia(post(TRACCIATI), GESTORE, DATI_VALIDI)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tracciatoId").isNumber())
                .andExpect(jsonPath("$.nome").value("Pista Nuova"))
                .andExpect(jsonPath("$.attivo").value(true));

        invia(post(TRACCIATI), GESTORE, "{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codice").value("RICHIESTA_NON_VALIDA"));

        invia(post(TRACCIATI), GESTORE,
                "{\"nome\": \"N\", \"descrizione\": \"D\", \"lunghezzaM\": 0, \"capienzaMassima\": 10}")
                .andExpect(status().isBadRequest());
    }

    @Test
    void permessiGestioneEVisibilita() throws Exception {
        Long attivo = inserisciTracciato(true);
        Long disattivato = inserisciTracciato(false);

        // Visitatore -> 401
        mockMvc.perform(post(TRACCIATI).contentType(MediaType.APPLICATION_JSON).content(DATI_VALIDI))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.codice").value("NON_AUTENTICATO"));

        // Cliente -> 403 in scrittura e 404 su tracciato disattivato
        invia(post(TRACCIATI), CLIENTE, DATI_VALIDI)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codice").value("NON_AUTORIZZATO"));
        invia(delete(TRACCIATI + "/" + attivo), CLIENTE, "").andExpect(status().isForbidden());
        mockMvc.perform(get(TRACCIATI + "/" + disattivato).header(HttpHeaders.AUTHORIZATION, CLIENTE))
                .andExpect(status().isNotFound());

        // Gestore vede anche il tracciato disattivato
        mockMvc.perform(get(TRACCIATI + "/" + disattivato).header(HttpHeaders.AUTHORIZATION, GESTORE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.attivo").value(false));
    }

    @Test
    void sessioneScadutaOUserServiceNonDisponibile() throws Exception {
        Long id = inserisciTracciato(true);

        mockMvc.perform(get(TRACCIATI + "/" + id).header(HttpHeaders.AUTHORIZATION, "Bearer token-scaduto"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.codice").value("NON_AUTENTICATO"));

        invia(post(TRACCIATI), "Bearer token-senza-risposta", DATI_VALIDI)
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.codice").value("SERVIZIO_DIPENDENTE_NON_DISPONIBILE"));
    }

    @Test
    void modificaTracciatoEErrori() throws Exception {
        Long attivo = inserisciTracciato(true);
        Long disattivato = inserisciTracciato(false);

        invia(patch(TRACCIATI + "/" + attivo), GESTORE, "{\"nome\": \"Nuovo nome\", \"capienzaMassima\": 20}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Nuovo nome"))
                .andExpect(jsonPath("$.capienzaMassima").value(20));

        invia(patch(TRACCIATI + "/" + attivo), GESTORE, "{}").andExpect(status().isBadRequest());
        invia(patch(TRACCIATI + "/999999999"), GESTORE, "{\"nome\": \"N\"}").andExpect(status().isNotFound());
        invia(patch(TRACCIATI + "/" + disattivato), GESTORE, "{\"nome\": \"N\"}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codice").value("TRACCIATO_NON_ATTIVO"));
    }

    @Test
    void capienzaNonRiducibileConAttivitaFuture() throws Exception {
        Long id = inserisciTracciato(true);
        inserisciAttivita(id, "GARA", 60, 8);

        invia(patch(TRACCIATI + "/" + id), GESTORE, "{\"capienzaMassima\": 7}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codice").value("TRACCIATO_CON_ATTIVITA_FUTURE"));

        invia(patch(TRACCIATI + "/" + id), GESTORE, "{\"capienzaMassima\": 8}")
                .andExpect(status().isOk());
    }

    @Test
    void disattivazioneEBloccoConAttivitaFuture() throws Exception {
        Long conStorico = inserisciTracciato(true);
        inserisciAttivita(conStorico, "GARA", -120, 12);

        disattiva(conStorico).andExpect(status().isNoContent());
        assertThat(attivoNelDatabase(conStorico)).isFalse();
        // Ripetere la disattivazione resta idempotente
        disattiva(conStorico).andExpect(status().isNoContent());

        Long conGaraFutura = inserisciTracciato(true);
        inserisciAttivita(conGaraFutura, "GARA", 60, 5);
        disattiva(conGaraFutura)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codice").value("TRACCIATO_CON_ATTIVITA_FUTURE"));
        assertThat(attivoNelDatabase(conGaraFutura)).isTrue();

        disattiva(999999999L).andExpect(status().isNotFound());
    }
}
