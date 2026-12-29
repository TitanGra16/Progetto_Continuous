package it.univaq.kartplay.booking.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import it.univaq.kartplay.booking.client.SessioneUtente;
import it.univaq.kartplay.booking.client.UserServiceClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AnnullamentoPrenotazioneTests {

    @Autowired private JdbcTemplate jdbc;
    @Autowired private MockMvc mvc;
    @MockitoBean private UserServiceClient utenti;

    private long sessioneId;
    private long prenotazioneId;

    @BeforeEach
    void preparaSessione() {
        when(utenti.verificaSessione("cliente")).thenReturn(new SessioneUtente(2L, "CLIENTE"));
        when(utenti.verificaSessione("altro")).thenReturn(new SessioneUtente(3L, "CLIENTE"));
        jdbc.update("""
                INSERT INTO tracciato (nome, descrizione, lunghezza_m, capienza_massima,
                                       attivo, data_creazione, data_modifica)
                VALUES ('Pista test', 'Circuito', 900, 2, 1, UTC_TIMESTAMP(), UTC_TIMESTAMP())
                """);
        jdbc.update("""
                INSERT INTO occupazione_tracciato (tracciato_id, tipo_occupazione, data_ora_inizio,
                                                   data_ora_fine, capienza_richiesta)
                VALUES (LAST_INSERT_ID(), 'SESSIONE', UTC_TIMESTAMP() + INTERVAL 1 HOUR,
                        UTC_TIMESTAMP() + INTERVAL 2 HOUR, 2)
                """);
        jdbc.update("INSERT INTO sessione (occupazione_id, data_creazione) VALUES (LAST_INSERT_ID(), UTC_TIMESTAMP())");
        sessioneId = jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        jdbc.update("""
                INSERT INTO prenotazione (sessione_id, utente_id, stato, data_creazione, data_modifica)
                VALUES (?, 2, 'CONFERMATA', UTC_TIMESTAMP(), UTC_TIMESTAMP()),
                       (?, 3, 'CONFERMATA', UTC_TIMESTAMP(), UTC_TIMESTAMP())
                """, sessioneId, sessioneId);
        prenotazioneId = jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    @Test
    void annullareDueVolteLiberaUnSoloPosto() throws Exception {
        annulla("cliente").andExpect(status().isNoContent());
        assertThat(confermate()).isEqualTo(1);
        annulla("cliente").andExpect(status().isNoContent());
        assertThat(confermate()).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT stato FROM prenotazione WHERE prenotazione_id = ?",
                String.class, prenotazioneId)).isEqualTo("ANNULLATA");
    }

    @Test
    void rifiutaPrenotazioneAltruiOSessioneIniziata() throws Exception {
        annulla("altro").andExpect(status().isNotFound())
                .andExpect(jsonPath("$.messaggio").value("Prenotazione non trovata."))
                .andExpect(jsonPath("$.codice").value("RISORSA_NON_TROVATA"));
        jdbc.update("""
                UPDATE occupazione_tracciato SET data_ora_inizio = UTC_TIMESTAMP() - INTERVAL 1 MINUTE
                WHERE occupazione_id = (SELECT occupazione_id FROM sessione WHERE sessione_id = ?)
                """, sessioneId);
        annulla("cliente").andExpect(status().isConflict())
                .andExpect(jsonPath("$.messaggio").value("La sessione è già iniziata."))
                .andExpect(jsonPath("$.codice").value("ATTIVITA_GIA_INIZIATA"));
        assertThat(confermate()).isEqualTo(2);
    }

    private ResultActions annulla(String token) throws Exception {
        return mvc.perform(delete("/api/v1/prenotazioni/{id}", prenotazioneId)
                .header("Authorization", "Bearer " + token));
    }

    private int confermate() {
        return jdbc.queryForObject("SELECT COUNT(*) FROM prenotazione WHERE sessione_id = ? AND stato = 'CONFERMATA'",
                Integer.class, sessioneId);
    }
}
