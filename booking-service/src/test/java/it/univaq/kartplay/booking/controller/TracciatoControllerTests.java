package it.univaq.kartplay.booking.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/**
 * Verifica {@code GET /api/v1/tracciati/{tracciatoId}} (UE-02) su un vero MySQL.
 * Tutte le richieste sono senza autenticazione, come quelle di un visitatore.
 *
 * <p>Ogni test inserisce solo i tracciati che gli servono. Con {@code @Transactional}
 * l'inserimento viene annullato alla fine del test, quindi gli altri dati non cambiano.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class TracciatoControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    /** Inserisce un tracciato e restituisce l'identificativo generato dal database. */
    private Long inserisciTracciato(String nome, boolean attivo) {
        jdbcTemplate.update("""
                INSERT INTO tracciato (nome, descrizione, lunghezza_m, capienza_massima,
                                       attivo, data_creazione, data_modifica)
                VALUES (?, 'Descrizione del circuito', 1200, 12, ?, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6))
                """, nome, attivo);
        return jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    @Test
    void catalogoSenzaAutenticazioneRestituisceSoloTracciatiAttiviOrdinati() throws Exception {
        inserisciTracciato("Pista disattivata", false);
        Long secondoId = inserisciTracciato("Pista Z", true);
        Long primoId = inserisciTracciato("Pista A", true);

        mockMvc.perform(get("/api/v1/tracciati"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].tracciatoId").value(primoId))
                .andExpect(jsonPath("$[0].nome").value("Pista A"))
                .andExpect(jsonPath("$[0].attivo").value(true))
                .andExpect(jsonPath("$[1].tracciatoId").value(secondoId))
                .andExpect(jsonPath("$[1].nome").value("Pista Z"))
                .andExpect(jsonPath("$[1].attivo").value(true));
    }

    @Test
    void catalogoSenzaTracciatiAttiviRestituisceListaVuota() throws Exception {
        inserisciTracciato("Pista disattivata", false);

        mockMvc.perform(get("/api/v1/tracciati"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void tracciatoAttivoRestituisce200ConIDati() throws Exception {
        Long id = inserisciTracciato("Circuito Gran Sasso", true);

        mockMvc.perform(get("/api/v1/tracciati/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tracciatoId").value(id))
                .andExpect(jsonPath("$.nome").value("Circuito Gran Sasso"))
                .andExpect(jsonPath("$.descrizione").value("Descrizione del circuito"))
                .andExpect(jsonPath("$.lunghezzaM").value(1200))
                .andExpect(jsonPath("$.capienzaMassima").value(12))
                .andExpect(jsonPath("$.attivo").value(true));
    }

    @Test
    void tracciatoInesistenteRestituisce404() throws Exception {
        mockMvc.perform(get("/api/v1/tracciati/999999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codice").value("RISORSA_NON_TROVATA"));
    }

    @Test
    void tracciatoDisattivatoRestituisce404AlVisitatore() throws Exception {
        Long id = inserisciTracciato("Anello Storico", false);

        mockMvc.perform(get("/api/v1/tracciati/" + id))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codice").value("RISORSA_NON_TROVATA"));
    }

    @Test
    void identificativoNonValidoRestituisce400() throws Exception {
        mockMvc.perform(get("/api/v1/tracciati/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codice").value("RICHIESTA_NON_VALIDA"));
    }
}
