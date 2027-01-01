package it.univaq.kartplay.race.controller;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import it.univaq.kartplay.race.client.BookingServiceClient;
import it.univaq.kartplay.race.client.GaraBooking;
import it.univaq.kartplay.race.client.SessioneUtente;
import it.univaq.kartplay.race.client.UserServiceClient;
import it.univaq.kartplay.race.exception.ServizioNonDisponibileException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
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

/** Test della consultazione delle proprie iscrizioni su MySQL (UE-17). */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ConsultazioneIscrizioniTests {
    private static final Instant ORA = Instant.now().truncatedTo(ChronoUnit.SECONDS);

    @Autowired private MockMvc mvc;
    @Autowired private JdbcTemplate jdbc;
    @MockitoBean private UserServiceClient utenti;
    @MockitoBean private BookingServiceClient booking;

    @BeforeEach
    void preparaDati() {
        when(utenti.verificaSessione("cliente")).thenReturn(new SessioneUtente(2L, "CLIENTE"));
        when(utenti.verificaSessione("senza-iscrizioni")).thenReturn(new SessioneUtente(4L, "CLIENTE"));
        when(utenti.verificaSessione("gestore")).thenReturn(new SessioneUtente(1L, "GESTORE"));
        when(booking.gare(null, null, null)).thenReturn(List.of(
                gara(10, -20), gara(11, -2), gara(12, 1), gara(13, 9)));

        jdbc.update("INSERT INTO gara_riferimento (gara_id) VALUES (10), (11), (12), (13)");
        jdbc.update("""
                INSERT INTO iscrizione (gara_id, utente_id, stato, data_creazione, data_modifica)
                VALUES (10, 2, 'CONFERMATA', NOW(6), NOW(6)),
                       (13, 2, 'CONFERMATA', NOW(6), NOW(6)),
                       (11, 2, 'CONFERMATA', NOW(6), NOW(6)),
                       (12, 2, 'ANNULLATA', NOW(6), NOW(6)),
                       (12, 3, 'CONFERMATA', NOW(6), NOW(6))
                """);
    }

    @Test
    void mostraSoloLeProprieIscrizioniNellOrdinePrevisto() throws Exception {
        consulta("cliente", "")
                .andExpect(status().isOk())
                // Future dalla più vicina, poi passate dalla più recente.
                .andExpect(jsonPath("$[*].garaId", contains(12, 13, 11, 10)))
                .andExpect(jsonPath("$[0].iscrizioneId").isNumber())
                .andExpect(jsonPath("$[0].nomeGara").value("Gara 12"))
                .andExpect(jsonPath("$[0].tracciatoId").value(1))
                .andExpect(jsonPath("$[0].nomeTracciato").value("Circuito Nord"))
                .andExpect(jsonPath("$[0].dataOraInizio").value(ORA.plus(1, ChronoUnit.DAYS).toString()))
                .andExpect(jsonPath("$[0].dataOraFine").isNotEmpty())
                .andExpect(jsonPath("$[0].stato").value("ANNULLATA"));
    }

    @Test
    void filtraPerStato() throws Exception {
        consulta("cliente", "?stato=ANNULLATA")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].garaId", contains(12)));
        consulta("cliente", "?stato=SCONOSCIUTO").andExpect(status().isBadRequest());
    }

    @Test
    void senzaIscrizioniRestituisceUnElencoVuotoAncheSeBookingNonRisponde() throws Exception {
        when(booking.gare(any(), any(), any())).thenThrow(new ServizioNonDisponibileException());

        consulta("senza-iscrizioni", "")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
        consulta("cliente", "")
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.codice").value("SERVIZIO_DIPENDENTE_NON_DISPONIBILE"));
    }

    @Test
    void nonRestituisceUnElencoParziale() throws Exception {
        when(booking.gare(null, null, null)).thenReturn(List.of(gara(12, 1)));

        consulta("cliente", "").andExpect(status().isServiceUnavailable());
    }

    @Test
    void consenteLAccessoSoloAiClienti() throws Exception {
        mvc.perform(get("/api/v1/iscrizioni/mie")).andExpect(status().isUnauthorized());
        consulta("gestore", "").andExpect(status().isForbidden());
    }

    private ResultActions consulta(String token, String filtro) throws Exception {
        return mvc.perform(get("/api/v1/iscrizioni/mie" + filtro)
                .header("Authorization", "Bearer " + token));
    }

    private static GaraBooking gara(long id, int giorni) {
        Instant inizio = ORA.plus(giorni, ChronoUnit.DAYS);
        return new GaraBooking(id, "Gara " + id, 1, "Circuito Nord", true,
                inizio, inizio.plus(45, ChronoUnit.MINUTES), 8);
    }
}
