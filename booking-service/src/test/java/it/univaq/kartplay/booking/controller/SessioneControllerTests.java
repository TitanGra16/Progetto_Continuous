package it.univaq.kartplay.booking.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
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
                """.formatted(tracciatoId, inizio, durata, capienza);
        MockHttpServletRequestBuilder richiesta = post(SESSIONI)
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpo);
        if (token != null) {
            richiesta.header(HttpHeaders.AUTHORIZATION, token);
        }
        return mockMvc.perform(richiesta);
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
                .andExpect(jsonPath("$.dataOraInizio").value(inizio.toString()))
                .andExpect(jsonPath("$.dataOraFine").value(inizio.plusMinutes(45).toString()))
                .andExpect(jsonPath("$.capienza").value(10));

        entityManager.flush();
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM sessione", Long.class)).isEqualTo(1L);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM occupazione_tracciato WHERE tracciato_id = ? AND tipo_occupazione = 'SESSIONE'",
                Long.class, tracciatoId)).isEqualTo(1L);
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
                .andExpect(status().isConflict());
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
