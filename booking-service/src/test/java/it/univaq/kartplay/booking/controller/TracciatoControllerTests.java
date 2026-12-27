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

/** Verifica catalogo e dettaglio pubblico dei tracciati (UE-01, UE-02) su MySQL. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class TracciatoControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private Long inserisciTracciato(String nome, boolean attivo) {
        jdbcTemplate.update("""
                INSERT INTO tracciato (nome, descrizione, lunghezza_m, capienza_massima,
                                       attivo, data_creazione, data_modifica)
                VALUES (?, 'Descrizione del circuito', 1200, 12, ?, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6))
                """, nome, attivo);
        return jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    @Test
    void catalogoRestituisceSoloTracciatiAttiviOrdinati() throws Exception {
        inserisciTracciato("Pista disattivata", false);
        Long secondoId = inserisciTracciato("Pista Z", true);
        Long primoId = inserisciTracciato("Pista A", true);

        mockMvc.perform(get("/api/v1/tracciati"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].tracciatoId").value(primoId))
                .andExpect(jsonPath("$[0].nome").value("Pista A"))
                .andExpect(jsonPath("$[1].tracciatoId").value(secondoId))
                .andExpect(jsonPath("$[1].nome").value("Pista Z"));
    }

    @Test
    void dettaglioTracciatoAttivo() throws Exception {
        Long id = inserisciTracciato("Circuito Gran Sasso", true);

        mockMvc.perform(get("/api/v1/tracciati/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tracciatoId").value(id))
                .andExpect(jsonPath("$.nome").value("Circuito Gran Sasso"))
                .andExpect(jsonPath("$.lunghezzaM").value(1200))
                .andExpect(jsonPath("$.attivo").value(true));
    }

    @Test
    void dettaglioErroriVisitatore() throws Exception {
        Long disattivato = inserisciTracciato("Anello Storico", false);

        mockMvc.perform(get("/api/v1/tracciati/999999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codice").value("RISORSA_NON_TROVATA"));

        mockMvc.perform(get("/api/v1/tracciati/" + disattivato))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codice").value("RISORSA_NON_TROVATA"));

        mockMvc.perform(get("/api/v1/tracciati/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codice").value("RICHIESTA_NON_VALIDA"));
    }
}
