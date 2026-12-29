package it.univaq.kartplay.booking.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import it.univaq.kartplay.booking.client.SessioneUtente;
import it.univaq.kartplay.booking.client.UserServiceClient;
import it.univaq.kartplay.booking.datamodel.OccupazioneTracciato;
import it.univaq.kartplay.booking.datamodel.OccupazioneTracciato.TipoOccupazione;
import it.univaq.kartplay.booking.repository.OccupazioneTracciatoRepository;
import jakarta.persistence.EntityManager;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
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

/** Verifica la creazione delle sessioni e i relativi permessi su MySQL. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class SessioneControllerTests {

    private static final String SESSIONI = "/api/v1/sessioni";
    private static final String GESTORE = "Bearer token-gestore";
    private static final String CLIENTE = "Bearer token-cliente";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private OccupazioneTracciatoRepository occupazioneRepository;

    @Autowired
    private EntityManager entityManager;

    @MockitoBean
    private UserServiceClient userServiceClient;

    @BeforeEach
    void preparaUtenti() {
        when(userServiceClient.verificaSessione("token-gestore"))
                .thenReturn(new SessioneUtente(1L, "GESTORE"));
        when(userServiceClient.verificaSessione("token-cliente"))
                .thenReturn(new SessioneUtente(2L, "CLIENTE"));
    }

    private Long inserisciTracciato(boolean attivo) {
        jdbcTemplate.update("""
                INSERT INTO tracciato (nome, descrizione, lunghezza_m, capienza_massima,
                                       attivo, data_creazione, data_modifica)
                VALUES ('Circuito', 'Descrizione', 1200, 12, ?, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6))
                """, attivo);
        return jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    private ResultActions creaSessione(
            Long tracciatoId, LocalDateTime inizio, int durata, int capienza, String token)
            throws Exception {
        String corpo = """
                {"tracciatoId": %d, "dataOraInizio": "%s", "durataMinuti": %d, "capienza": %d}
                """.formatted(tracciatoId, inizio.toInstant(ZoneOffset.UTC), durata, capienza);
        MockHttpServletRequestBuilder richiesta = post(SESSIONI)
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpo);
        if (token != null) {
            richiesta.header(HttpHeaders.AUTHORIZATION, token);
        }
        return mockMvc.perform(richiesta);
    }

    private static String isoUtc(LocalDateTime dataOra) {
        return dataOra.toInstant(ZoneOffset.UTC).toString();
    }

    private void inserisciOccupazione(Long tracciatoId, String tipo, LocalDateTime inizio, LocalDateTime fine) {
        occupazioneRepository.save(new OccupazioneTracciato(
                tracciatoId, TipoOccupazione.valueOf(tipo), inizio, fine, 8));
    }

    @Test
    void gestoreCreaSessioneSuTracciatoAttivo() throws Exception {
        Long tracciatoId = inserisciTracciato(true);
        LocalDateTime inizio = LocalDateTime.now(ZoneOffset.UTC).plusHours(2).withNano(0);

        creaSessione(tracciatoId, inizio, 45, 10, GESTORE)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.sessioneId").isNumber())
                .andExpect(jsonPath("$.tracciatoId").value(tracciatoId))
                .andExpect(jsonPath("$.dataOraInizio").value(isoUtc(inizio)))
                .andExpect(jsonPath("$.dataOraFine").value(isoUtc(inizio.plusMinutes(45))))
                .andExpect(jsonPath("$.capienza").value(10));

        entityManager.flush();
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM sessione", Long.class)).isEqualTo(1L);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM occupazione_tracciato WHERE tracciato_id = ? AND tipo_occupazione = 'SESSIONE'",
                Long.class, tracciatoId)).isEqualTo(1L);
    }

    @Test
    void gestoreConsultaSessioniFutureConDisponibilita() throws Exception {
        Long tracciatoId = inserisciTracciato(true);
        LocalDateTime inizio = LocalDateTime.now(ZoneOffset.UTC).plusHours(2).withNano(0);

        creaSessione(tracciatoId, inizio, 45, 10, GESTORE)
                .andExpect(status().isCreated());

        Long sessioneId = jdbcTemplate.queryForObject("SELECT sessione_id FROM sessione", Long.class);
        jdbcTemplate.update("""
                INSERT INTO prenotazione
                    (sessione_id, utente_id, stato, data_creazione, data_modifica)
                VALUES (?, 99, 'CONFERMATA', UTC_TIMESTAMP(6), UTC_TIMESTAMP(6)),
                       (?, 100, 'ANNULLATA', UTC_TIMESTAMP(6), UTC_TIMESTAMP(6))
                """, sessioneId, sessioneId);

        assertThat(jdbcTemplate.queryForObject("SELECT @@session.time_zone", String.class))
                .as("fuso orario della connessione MySQL")
                .isEqualTo("+00:00");
        assertThat(jdbcTemplate.queryForObject("""
                SELECT DATE_FORMAT(o.data_ora_inizio, '%Y-%m-%dT%H:%i:%s')
                FROM sessione s
                JOIN occupazione_tracciato o ON o.occupazione_id = s.occupazione_id
                """, String.class)).isEqualTo(
                inizio.format(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss")));

        mockMvc.perform(get(SESSIONI).header(HttpHeaders.AUTHORIZATION, GESTORE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].tracciatoId").value(tracciatoId))
                .andExpect(jsonPath("$[0].nomeTracciato").value("Circuito"))
                .andExpect(jsonPath("$[0].dataOraInizio").value(isoUtc(inizio)))
                .andExpect(jsonPath("$[0].dataOraFine").value(isoUtc(inizio.plusMinutes(45))))
                .andExpect(jsonPath("$[0].capienza").value(10))
                .andExpect(jsonPath("$[0].postiOccupati").value(1))
                .andExpect(jsonPath("$[0].postiDisponibili").value(9))
                .andExpect(jsonPath("$[0].prenotabile").value(true));

        mockMvc.perform(get(SESSIONI).header(HttpHeaders.AUTHORIZATION, CLIENTE))
                .andExpect(status().isOk());
        mockMvc.perform(get(SESSIONI))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void filtraSessioniFuturePerTracciatoEIntervallo() throws Exception {
        Long tracciato1 = inserisciTracciato(true);
        Long tracciato2 = inserisciTracciato(true);
        LocalDateTime tra2Ore = LocalDateTime.now(ZoneOffset.UTC).plusHours(2).withNano(0);
        LocalDateTime tra6Ore = LocalDateTime.now(ZoneOffset.UTC).plusHours(6).withNano(0);

        creaSessione(tracciato1, tra2Ore, 30, 8, GESTORE).andExpect(status().isCreated());
        creaSessione(tracciato2, tra6Ore, 30, 8, GESTORE).andExpect(status().isCreated());

        // Filtro per tracciato
        mockMvc.perform(get(SESSIONI)
                        .param("tracciatoId", String.valueOf(tracciato1))
                        .header(HttpHeaders.AUTHORIZATION, CLIENTE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].tracciatoId").value(tracciato1));

        // Filtro per intervallo temporale
        mockMvc.perform(get(SESSIONI)
                        .param("da", isoUtc(tra6Ore.minusMinutes(30)))
                        .param("a", isoUtc(tra6Ore.plusMinutes(30)))
                        .header(HttpHeaders.AUTHORIZATION, CLIENTE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].tracciatoId").value(tracciato2));

        // Filtri non validi -> 400 RICHIESTA_NON_VALIDA
        mockMvc.perform(get(SESSIONI)
                        .param("tracciatoId", "0")
                        .header(HttpHeaders.AUTHORIZATION, CLIENTE))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codice").value("RICHIESTA_NON_VALIDA"));

        mockMvc.perform(get(SESSIONI)
                        .param("da", isoUtc(tra6Ore))
                        .param("a", isoUtc(tra2Ore))
                        .header(HttpHeaders.AUTHORIZATION, CLIENTE))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codice").value("RICHIESTA_NON_VALIDA"));

        // Una sessione su un tracciato disattivato non deve comparire in elenco
        jdbcTemplate.update("UPDATE tracciato SET attivo = FALSE WHERE tracciato_id = ?", tracciato1);
        mockMvc.perform(get(SESSIONI)
                        .param("tracciatoId", String.valueOf(tracciato1))
                        .header(HttpHeaders.AUTHORIZATION, CLIENTE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        // Una sessione futura piena resta visibile con postiDisponibili = 0 e prenotabile = false
        Long sessioneTracciato2 = jdbcTemplate.queryForObject("""
                SELECT s.sessione_id FROM sessione s
                JOIN occupazione_tracciato o ON o.occupazione_id = s.occupazione_id
                WHERE o.tracciato_id = ?
                """, Long.class, tracciato2);
        for (int u = 1; u <= 8; u++) {
            jdbcTemplate.update("""
                    INSERT INTO prenotazione
                        (sessione_id, utente_id, stato, data_creazione, data_modifica)
                    VALUES (?, ?, 'CONFERMATA', UTC_TIMESTAMP(6), UTC_TIMESTAMP(6))
                    """, sessioneTracciato2, 200 + u);
        }
        mockMvc.perform(get(SESSIONI)
                        .param("tracciatoId", String.valueOf(tracciato2))
                        .header(HttpHeaders.AUTHORIZATION, CLIENTE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].postiOccupati").value(8))
                .andExpect(jsonPath("$[0].postiDisponibili").value(0))
                .andExpect(jsonPath("$[0].prenotabile").value(false));
    }

    @Test
    void rifiutaDatiInvalidiECapienzaSuperiore() throws Exception {
        Long tracciatoId = inserisciTracciato(true);
        LocalDateTime inizio = LocalDateTime.now(ZoneOffset.UTC).plusHours(2).withNano(0);

        creaSessione(tracciatoId, inizio, 0, 8, GESTORE)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codice").value("RICHIESTA_NON_VALIDA"));

        creaSessione(tracciatoId, inizio, 45, 13, GESTORE)
                .andExpect(status().isConflict());
    }

    @Test
    void rifiutaSessioneConOrarioPassato() throws Exception {
        Long tracciatoId = inserisciTracciato(true);
        LocalDateTime inizioPassato = LocalDateTime.now(ZoneOffset.UTC).minusHours(1).withNano(0);

        creaSessione(tracciatoId, inizioPassato, 45, 8, GESTORE)
                .andExpect(status().isConflict());
    }

    @Test
    void rifiutaSessioneSuTracciatoDisattivato() throws Exception {
        Long tracciatoId = inserisciTracciato(false);
        LocalDateTime inizio = LocalDateTime.now(ZoneOffset.UTC).plusHours(2).withNano(0);

        creaSessione(tracciatoId, inizio, 45, 8, GESTORE)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codice").value("TRACCIATO_NON_ATTIVO"));
    }

    @Test
    void rifiutaSovrapposizioneConSessioneEsistente() throws Exception {
        verificaSovrapposizione("SESSIONE");
    }

    @Test
    void rifiutaSovrapposizioneConGaraEsistente() throws Exception {
        verificaSovrapposizione("GARA");
    }
    
    private void verificaSovrapposizione(String tipoOccupazione) throws Exception {
        Long tracciatoId = inserisciTracciato(true);
        LocalDateTime inizio = LocalDateTime.now(ZoneOffset.UTC).plusHours(2).withNano(0);
        inserisciOccupazione(tracciatoId, tipoOccupazione, inizio, inizio.plusMinutes(60));

        assertThat(occupazioneRepository.esisteSovrapposizione(
                tracciatoId, inizio.plusMinutes(30), inizio.plusMinutes(60))).isTrue();

        assertThat(jdbcTemplate.queryForObject("""
            SELECT COUNT(*) FROM occupazione_tracciato
            WHERE tracciato_id = ? AND tipo_occupazione = ?
            """, Long.class, tracciatoId, tipoOccupazione))
        .isEqualTo(1L);

        creaSessione(tracciatoId, inizio.plusMinutes(30), 30, 8, GESTORE)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codice").value("SOVRAPPOSIZIONE"));
    }

    @Test
    void rifiutaCreazioneDaClienteEVisitatore() throws Exception {
        Long tracciatoId = inserisciTracciato(true);
        LocalDateTime inizio = LocalDateTime.now(ZoneOffset.UTC).plusHours(2).withNano(0);

        creaSessione(tracciatoId, inizio, 45, 8, CLIENTE)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codice").value("NON_AUTORIZZATO"));

        creaSessione(tracciatoId, inizio, 45, 8, null)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.codice").value("NON_AUTENTICATO"));
    }
}
