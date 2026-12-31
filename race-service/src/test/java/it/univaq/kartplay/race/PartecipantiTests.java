package it.univaq.kartplay.race;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import it.univaq.kartplay.race.client.*;
import it.univaq.kartplay.race.client.UserServiceClient.NomePubblico;
import it.univaq.kartplay.race.config.SecurityConfig;
import it.univaq.kartplay.race.controller.PartecipantiController;
import it.univaq.kartplay.race.repository.PartecipanteRepository;
import it.univaq.kartplay.race.repository.PartecipanteRepository.Iscritto;
import it.univaq.kartplay.race.service.PartecipantiService;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@EnableWebSecurity
@WebMvcTest(PartecipantiController.class)
@Import({SecurityConfig.class, PartecipantiService.class})
class PartecipantiTests {
    private static final String URL = "/api/v1/gare/7/iscrizioni";
    @Autowired MockMvc mvc;
    @MockitoBean BookingServiceClient booking;
    @MockitoBean UserServiceClient utenti;
    @MockitoBean PartecipanteRepository repository;

    @BeforeEach
    void prepara() {
        when(utenti.verificaSessione("gestore")).thenReturn(new SessioneUtente(1L, "GESTORE"));
        when(booking.gare(null, null, null)).thenReturn(List.of(new GaraBooking(7, "Trofeo", 2,
                "Gran Sasso", true, Instant.EPOCH, Instant.EPOCH.plusSeconds(600), 10)));
    }

    @Test
    void gestoreVedeTempiEConteggiAggiornati() throws Exception {
        when(repository.confermati(7)).thenReturn(List.of(new Iscritto(3, 5, 60701L),
                new Iscritto(4, 6, null))).thenReturn(List.of());
        when(utenti.nomiPubblici(List.of(5L, 6L))).thenReturn(Map.of(
                6L, new NomePubblico(6, "Luca", "Verdi"), 5L, new NomePubblico(5, "Ada", "Rossi")));
        mvc.perform(get(URL).header("Authorization", "Bearer gestore"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.numeroIscritti").value(2))
                .andExpect(jsonPath("$.postiDisponibili").value(8))
                .andExpect(jsonPath("$.partecipanti[0].nome").value("Ada"))
                .andExpect(jsonPath("$.partecipanti[0].tempoMiglioreMs").value(60701))
                .andExpect(jsonPath("$.partecipanti[1].tempoMiglioreMs").doesNotExist());
        mvc.perform(get(URL).header("Authorization", "Bearer gestore"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.numeroIscritti").value(0))
                .andExpect(jsonPath("$.postiDisponibili").value(10))
                .andExpect(jsonPath("$.partecipanti").isEmpty());
    }

    @Test
    void clienteEVisitatoreNonAccedono() throws Exception {
        when(utenti.verificaSessione("cliente")).thenReturn(new SessioneUtente(2L, "CLIENTE"));
        mvc.perform(get(URL).header("Authorization", "Bearer cliente")).andExpect(status().isForbidden());
        mvc.perform(get(URL)).andExpect(status().isUnauthorized());
        verifyNoInteractions(repository);
    }

    @Test
    void nomiIncompletiNonProduconoUnaListaParziale() throws Exception {
        when(repository.confermati(7)).thenReturn(List.of(new Iscritto(3, 5, null), new Iscritto(4, 6, null)));
        when(utenti.nomiPubblici(List.of(5L, 6L))).thenReturn(Map.of(5L, new NomePubblico(5, "Ada", "Rossi")));
        mvc.perform(get(URL).header("Authorization", "Bearer gestore"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.partecipanti").doesNotExist());
    }

    @Test
    void garaInesistente() throws Exception {
        mvc.perform(get("/api/v1/gare/8/iscrizioni").header("Authorization", "Bearer gestore"))
                .andExpect(status().isNotFound());
        verifyNoInteractions(repository);
    }
}
