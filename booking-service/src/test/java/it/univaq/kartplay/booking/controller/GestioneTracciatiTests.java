package it.univaq.kartplay.booking.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import it.univaq.kartplay.booking.client.SessioneUtente;
import it.univaq.kartplay.booking.client.UserServiceClient;
import it.univaq.kartplay.booking.exception.NonAutenticatoException;
import it.univaq.kartplay.booking.exception.ServizioNonDisponibileException;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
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

/**
 * Verifica la gestione dei tracciati (UE-03) su un vero MySQL.
 * Lo User Service è simulato; i dati inseriti vengono annullati alla fine di ogni test.
 */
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

    /** Inserisce un tracciato con capienza 12 e restituisce il suo identificativo. */
    private Long inserisciTracciato(boolean attivo) {
        jdbcTemplate.update("""
                INSERT INTO tracciato (nome, descrizione, lunghezza_m, capienza_massima,
                                       attivo, data_creazione, data_modifica)
                VALUES ('Circuito', 'Descrizione', 1200, 12, ?, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6))
                """, attivo);
        return jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    /** Inserisce un'attività di un'ora che inizia tra i minuti indicati (negativi: già iniziata). */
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

    /** Legge lo stato dal database, dopo aver scritto le modifiche ancora in sospeso. */
    private boolean attivoNelDatabase(Long id) {
        entityManager.flush();
        return jdbcTemplate.queryForObject(
                "SELECT attivo FROM tracciato WHERE tracciato_id = ?", Boolean.class, id);
    }

    // --- Creazione ---

    @Test
    void gestoreCreaUnTracciatoAttivo() throws Exception {
        invia(post(TRACCIATI), GESTORE, DATI_VALIDI)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tracciatoId").isNumber())
                .andExpect(jsonPath("$.nome").value("Pista Nuova"))
                .andExpect(jsonPath("$.lunghezzaM").value(900))
                .andExpect(jsonPath("$.capienzaMassima").value(10))
                .andExpect(jsonPath("$.attivo").value(true));

        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM tracciato WHERE nome = 'Pista Nuova'", Integer.class)).isEqualTo(1);
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "",
        "{}",
        "{\"nome\": \"  \", \"descrizione\": \"D\", \"lunghezzaM\": 900, \"capienzaMassima\": 10}",
        "{\"nome\": \"N\", \"lunghezzaM\": 900, \"capienzaMassima\": 10}",
        "{\"nome\": \"N\", \"descrizione\": \"D\", \"lunghezzaM\": 0, \"capienzaMassima\": 10}",
        "{\"nome\": \"N\", \"descrizione\": \"D\", \"lunghezzaM\": 900, \"capienzaMassima\": -1}",
        "{\"nome\": \"N\", \"descrizione\": \"D\", \"lunghezzaM\": 900.5, \"capienzaMassima\": 10}",
        "{\"nome\": \"N\", \"descrizione\": \"D\", \"lunghezzaM\": \"lunga\", \"capienzaMassima\": 10}"
    })
    void datiNonValidiRifiutati(String corpo) throws Exception {
        invia(post(TRACCIATI), GESTORE, corpo)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codice").value("RICHIESTA_NON_VALIDA"));
    }

    @Test
    void testiTroppoLunghiRifiutati() throws Exception {
        Long id = inserisciTracciato(true);

        invia(patch(TRACCIATI + "/" + id), GESTORE, "{\"nome\": \"" + "a".repeat(150) + "\"}")
                .andExpect(status().isOk());
        invia(patch(TRACCIATI + "/" + id), GESTORE, "{\"nome\": \"" + "a".repeat(151) + "\"}")
                .andExpect(status().isBadRequest());
        invia(patch(TRACCIATI + "/" + id), GESTORE, "{\"descrizione\": \"" + "a".repeat(1001) + "\"}")
                .andExpect(status().isBadRequest());
    }

    // --- Permessi ---

    @Test
    void visitatoreNonPuoGestireITracciati() throws Exception {
        Long id = inserisciTracciato(true);

        mockMvc.perform(post(TRACCIATI)
                        .header(HttpHeaders.ORIGIN, "http://localhost:8080")
                        .contentType(MediaType.APPLICATION_JSON).content(DATI_VALIDI))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:8080"))
                .andExpect(jsonPath("$.codice").value("NON_AUTENTICATO"));
        mockMvc.perform(delete(TRACCIATI + "/" + id)).andExpect(status().isUnauthorized());
        assertThat(attivoNelDatabase(id)).isTrue();
    }

    @Test
    void clienteNonPuoGestireITracciati() throws Exception {
        Long id = inserisciTracciato(true);

        invia(post(TRACCIATI), CLIENTE, DATI_VALIDI)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codice").value("NON_AUTORIZZATO"));
        invia(patch(TRACCIATI + "/" + id), CLIENTE, "{\"nome\": \"Altro\"}").andExpect(status().isForbidden());
        invia(delete(TRACCIATI + "/" + id), CLIENTE, "").andExpect(status().isForbidden());
        assertThat(attivoNelDatabase(id)).isTrue();
    }

    @Test
    void sessioneScadutaRifiutataAncheInLettura() throws Exception {
        Long id = inserisciTracciato(true);

        mockMvc.perform(get(TRACCIATI + "/" + id).header(HttpHeaders.AUTHORIZATION, "Bearer token-scaduto"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.codice").value("NON_AUTENTICATO"));
        mockMvc.perform(get(TRACCIATI + "/" + id).header(HttpHeaders.AUTHORIZATION, "Basic abc"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void userServiceNonDisponibileRestituisce503() throws Exception {
        invia(post(TRACCIATI), "Bearer token-senza-risposta", DATI_VALIDI)
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.codice").value("SERVIZIO_DIPENDENTE_NON_DISPONIBILE"));
    }

    @Test
    void soloIlGestoreVedeUnTracciatoDisattivato() throws Exception {
        Long id = inserisciTracciato(false);

        mockMvc.perform(get(TRACCIATI + "/" + id).header(HttpHeaders.AUTHORIZATION, GESTORE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.attivo").value(false));
        mockMvc.perform(get(TRACCIATI + "/" + id).header(HttpHeaders.AUTHORIZATION, CLIENTE))
                .andExpect(status().isNotFound());
    }

    // --- Modifica ---

    @Test
    void modificaSoloICampiIndicati() throws Exception {
        Long id = inserisciTracciato(true);

        invia(patch(TRACCIATI + "/" + id), GESTORE, "{\"nome\": \"Nuovo nome\", \"capienzaMassima\": 20}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Nuovo nome"))
                .andExpect(jsonPath("$.descrizione").value("Descrizione"))
                .andExpect(jsonPath("$.lunghezzaM").value(1200))
                .andExpect(jsonPath("$.capienzaMassima").value(20));

        entityManager.flush();
        assertThat(jdbcTemplate.queryForObject(
                "SELECT nome FROM tracciato WHERE tracciato_id = ?", String.class, id)).isEqualTo("Nuovo nome");
    }

    @Test
    void modificaNonPossibile() throws Exception {
        Long attivo = inserisciTracciato(true);
        Long disattivato = inserisciTracciato(false);

        invia(patch(TRACCIATI + "/" + attivo), GESTORE, "{}").andExpect(status().isBadRequest());
        invia(patch(TRACCIATI + "/999999999"), GESTORE, "{\"nome\": \"N\"}").andExpect(status().isNotFound());
        invia(patch(TRACCIATI + "/" + disattivato), GESTORE, "{\"nome\": \"N\"}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codice").value("TRACCIATO_NON_ATTIVO"));
    }

    @Test
    void capienzaRidottaSoloSeBastaPerLeAttivitaProgrammate() throws Exception {
        Long id = inserisciTracciato(true);
        inserisciAttivita(id, "GARA", 60, 8);

        invia(patch(TRACCIATI + "/" + id), GESTORE, "{\"capienzaMassima\": 7}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codice").value("TRACCIATO_CON_ATTIVITA_FUTURE"))
                .andExpect(jsonPath("$.messaggio").value(
                        "C'è già una gara prenotata su questo tracciato: la nuova capienza non basta."));
        invia(patch(TRACCIATI + "/" + id), GESTORE, "{\"capienzaMassima\": 8}").andExpect(status().isOk());
    }

    // --- Disattivazione ---

    @Test
    void disattivazioneConservaIlTracciatoELoStorico() throws Exception {
        Long id = inserisciTracciato(true);
        inserisciAttivita(id, "GARA", -120, 12);

        disattiva(id).andExpect(status().isNoContent());

        assertThat(attivoNelDatabase(id)).isFalse();
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM occupazione_tracciato WHERE tracciato_id = ?", Integer.class, id)).isEqualTo(1);
        mockMvc.perform(get(TRACCIATI + "/" + id)).andExpect(status().isNotFound());
        // Ripetere la richiesta non è un errore.
        disattiva(id).andExpect(status().isNoContent());
    }

    @Test
    void disattivazioneRifiutataConUnaGaraFutura() throws Exception {
        Long id = inserisciTracciato(true);
        inserisciAttivita(id, "GARA", 60, 5);

        disattiva(id)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codice").value("TRACCIATO_CON_ATTIVITA_FUTURE"))
                .andExpect(jsonPath("$.messaggio").value(
                        "C'è già una gara prenotata su questo tracciato: non puoi disattivarlo."));
        assertThat(attivoNelDatabase(id)).isTrue();
    }

    @Test
    void disattivazioneRifiutataConUnaSessioneInCorso() throws Exception {
        Long id = inserisciTracciato(true);
        inserisciAttivita(id, "SESSIONE", -30, 5);

        disattiva(id)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.messaggio").value(
                        "C'è già una sessione prenotata su questo tracciato: non puoi disattivarlo."));
    }

    @Test
    void disattivazioneDiUnTracciatoInesistente() throws Exception {
        disattiva(999999999L).andExpect(status().isNotFound());
    }
}
