package it.univaq.kartplay.booking.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import it.univaq.kartplay.booking.client.SessioneUtente;
import it.univaq.kartplay.booking.client.UserServiceClient;
import it.univaq.kartplay.booking.client.UtenteNome;
import it.univaq.kartplay.booking.exception.ServizioNonDisponibileException;
import jakarta.persistence.EntityManager;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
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

/** Verifica la prenotazione delle sessioni su MySQL (UE-08). */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class PrenotazioneControllerTests {

    private static final long UTENTE = 2L;
    private static final String CLIENTE = "Bearer token-cliente";
    private static final String GESTORE = "Bearer token-gestore";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private EntityManager entityManager;

    @MockitoBean
    private UserServiceClient userServiceClient;

    private final LocalDateTime domani = LocalDateTime.now(ZoneOffset.UTC).plusDays(1).withNano(0);

    @BeforeEach
    void preparaUtenti() {
        when(userServiceClient.verificaSessione("token-cliente"))
                .thenReturn(new SessioneUtente(UTENTE, "CLIENTE"));
        when(userServiceClient.verificaSessione("token-gestore"))
                .thenReturn(new SessioneUtente(1L, "GESTORE"));
    }

    private Long ultimoId() {
        return jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    /** Inserisce una sessione di 30 minuti su un nuovo tracciato. */
    private Long inserisciSessione(LocalDateTime inizio, int capienza) {
        jdbcTemplate.update("""
                INSERT INTO tracciato (nome, descrizione, lunghezza_m, capienza_massima,
                                       attivo, data_creazione, data_modifica)
                VALUES ('Circuito', 'Descrizione', 1200, 12, TRUE, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6))
                """);
        jdbcTemplate.update("""
                INSERT INTO occupazione_tracciato (tracciato_id, tipo_occupazione, data_ora_inizio,
                                                   data_ora_fine, capienza_richiesta)
                VALUES (?, 'SESSIONE', ?, ?, ?)
                """, ultimoId(), inizio, inizio.plusMinutes(30), capienza);
        jdbcTemplate.update(
                "INSERT INTO sessione (occupazione_id, data_creazione) VALUES (?, UTC_TIMESTAMP(6))", ultimoId());
        return ultimoId();
    }

    private Long inserisciPrenotazione(Long sessioneId, long utenteId, String stato) {
        jdbcTemplate.update("""
                INSERT INTO prenotazione (sessione_id, utente_id, stato, data_creazione, data_modifica)
                VALUES (?, ?, ?, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6))
                """, sessioneId, utenteId, stato);
        return ultimoId();
    }

    private ResultActions prenota(Object sessioneId, String token) throws Exception {
        return mockMvc.perform(post("/api/v1/sessioni/{id}/prenotazioni", sessioneId)
                .header(HttpHeaders.AUTHORIZATION, token));
    }

    private void verificaRifiuto(Long sessioneId, String codice) throws Exception {
        prenota(sessioneId, CLIENTE)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codice").value(codice))
                .andExpect(jsonPath("$.messaggio").isNotEmpty());
    }

    @Test
    void prenotaConsultaAnnullaERiprenotaUltimoPosto() throws Exception {
        Long sessioneId = inserisciSessione(domani, 1);
        prenota(sessioneId, CLIENTE).andExpect(status().isCreated());
        entityManager.flush();
        entityManager.clear();
        Long id = jdbcTemplate.queryForObject(
                "SELECT prenotazione_id FROM prenotazione WHERE sessione_id = ? AND utente_id = ?",
                Long.class, sessioneId, UTENTE);
        mockMvc.perform(get("/api/v1/prenotazioni/mie").header(HttpHeaders.AUTHORIZATION, CLIENTE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].prenotazioneId").value(id))
                .andExpect(jsonPath("$[0].stato").value("CONFERMATA"));
        verificaPosti(0);
        mockMvc.perform(delete("/api/v1/prenotazioni/{id}", id).header(HttpHeaders.AUTHORIZATION, CLIENTE))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/v1/prenotazioni/mie").header(HttpHeaders.AUTHORIZATION, CLIENTE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].stato").value("ANNULLATA"));
        verificaPosti(1);
        prenota(sessioneId, CLIENTE).andExpect(status().isOk())
                .andExpect(jsonPath("$.prenotazioneId").value(id))
                .andExpect(jsonPath("$.stato").value("CONFERMATA"));
        entityManager.flush();
        verificaPosti(0);
    }

    private void verificaPosti(int disponibili) throws Exception {
        mockMvc.perform(get("/api/v1/sessioni").header(HttpHeaders.AUTHORIZATION, CLIENTE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].postiDisponibili").value(disponibili));
    }

    @Test
    void clientePrenotaEIPostiDiminuiscono() throws Exception {
        Long sessioneId = inserisciSessione(domani, 5);

        prenota(sessioneId, CLIENTE)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.prenotazioneId").isNumber())
                .andExpect(jsonPath("$.sessioneId").value(sessioneId))
                .andExpect(jsonPath("$.stato").value("CONFERMATA"));

        mockMvc.perform(get("/api/v1/sessioni").header(HttpHeaders.AUTHORIZATION, CLIENTE))
                .andExpect(jsonPath("$[0].postiOccupati").value(1))
                .andExpect(jsonPath("$[0].postiDisponibili").value(4));
    }

    @Test
    void riattivaLaPrenotazioneAnnullata() throws Exception {
        Long sessioneId = inserisciSessione(domani, 1);
        Long prenotazioneId = inserisciPrenotazione(sessioneId, UTENTE, "ANNULLATA");

        prenota(sessioneId, CLIENTE)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.prenotazioneId").value(prenotazioneId))
                .andExpect(jsonPath("$.stato").value("CONFERMATA"));

        entityManager.flush();
        assertThat(jdbcTemplate.queryForList(
                "SELECT stato FROM prenotazione WHERE sessione_id = ?", String.class, sessioneId))
                .containsExactly("CONFERMATA");
    }

    @Test
    void rifiutaSessionePienaAncheSeLaPrenotazioneEraAnnullata() throws Exception {
        Long sessioneId = inserisciSessione(domani, 1);
        inserisciPrenotazione(sessioneId, 99, "CONFERMATA");
        verificaRifiuto(sessioneId, "POSTI_ESAURITI");

        inserisciPrenotazione(sessioneId, UTENTE, "ANNULLATA");
        verificaRifiuto(sessioneId, "POSTI_ESAURITI");
    }

    @Test
    void rifiutaSessioneGiaIniziata() throws Exception {
        LocalDateTime pocoFa = LocalDateTime.now(ZoneOffset.UTC).minusMinutes(5);
        verificaRifiuto(inserisciSessione(pocoFa, 5), "ATTIVITA_GIA_INIZIATA");
    }

    @Test
    void rifiutaSessioneSuTracciatoDisattivato() throws Exception {
        Long sessioneId = inserisciSessione(domani, 5);
        jdbcTemplate.update("""
                UPDATE tracciato t
                JOIN occupazione_tracciato o ON o.tracciato_id = t.tracciato_id
                JOIN sessione s ON s.occupazione_id = o.occupazione_id
                SET t.attivo = FALSE
                WHERE s.sessione_id = ?
                """, sessioneId);
        verificaRifiuto(sessioneId, "TRACCIATO_NON_ATTIVO");
    }

    @Test
    void sessioneGiaPrenotataHaPrecedenzaSuPostiEsauriti() throws Exception {
        Long sessioneId = inserisciSessione(domani, 1);
        inserisciPrenotazione(sessioneId, UTENTE, "CONFERMATA");
        verificaRifiuto(sessioneId, "PRENOTAZIONE_ATTIVA_ESISTENTE");
    }

    @Test
    void rifiutaSessioneSovrappostaSuUnAltroTracciato() throws Exception {
        Long prenotata = inserisciSessione(domani, 5);
        Long prenotazioneId = inserisciPrenotazione(prenotata, UTENTE, "CONFERMATA");
        Long sovrapposta = inserisciSessione(domani.plusMinutes(15), 5);
        Long consecutiva = inserisciSessione(domani.plusMinutes(30), 5);

        verificaRifiuto(sovrapposta, "SOVRAPPOSIZIONE");
        prenota(consecutiva, CLIENTE).andExpect(status().isCreated());

        // Annullate entrambe, l'orario torna libero.
        entityManager.flush();
        jdbcTemplate.update("UPDATE prenotazione SET stato = 'ANNULLATA' WHERE prenotazione_id >= ?", prenotazioneId);
        prenota(sovrapposta, CLIENTE).andExpect(status().isCreated());
    }

    @Test
    void rifiutaSessioneInesistenteOIdentificativoNonValido() throws Exception {
        prenota(999_999, CLIENTE)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codice").value("RISORSA_NON_TROVATA"));
        prenota(0, CLIENTE).andExpect(status().isBadRequest());
        prenota("abc", CLIENTE).andExpect(status().isBadRequest());
    }

    @Test
    void soloIlClientePuoPrenotare() throws Exception {
        Long sessioneId = inserisciSessione(domani, 5);

        prenota(sessioneId, GESTORE).andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/sessioni/{id}/prenotazioni", sessioneId))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void clienteConsultaSoloLePropriePrenotazioni() throws Exception {
        Long primaSessione = inserisciSessione(domani, 5);
        Long secondaSessione = inserisciSessione(domani.plusHours(2), 5);
        Long pConfermata = inserisciPrenotazione(secondaSessione, UTENTE, "CONFERMATA");
        Long pAnnullata = inserisciPrenotazione(primaSessione, UTENTE, "ANNULLATA");
        // Prenotazione di un altro cliente: non deve mai apparire.
        inserisciPrenotazione(primaSessione, 99, "CONFERMATA");

        mockMvc.perform(get("/api/v1/prenotazioni/mie").header(HttpHeaders.AUTHORIZATION, CLIENTE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].prenotazioneId").value(pConfermata))
                .andExpect(jsonPath("$[0].sessioneId").value(secondaSessione))
                .andExpect(jsonPath("$[0].nomeTracciato").value("Circuito"))
                .andExpect(jsonPath("$[0].stato").value("CONFERMATA"))
                .andExpect(jsonPath("$[1].prenotazioneId").value(pAnnullata))
                .andExpect(jsonPath("$[1].stato").value("ANNULLATA"));

        mockMvc.perform(get("/api/v1/prenotazioni/mie")
                        .param("stato", "CONFERMATA")
                        .header(HttpHeaders.AUTHORIZATION, CLIENTE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].prenotazioneId").value(pConfermata));

        mockMvc.perform(get("/api/v1/prenotazioni/mie")
                        .param("stato", "NON_VALIDO")
                        .header(HttpHeaders.AUTHORIZATION, CLIENTE))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codice").value("RICHIESTA_NON_VALIDA"));
    }

    @Test
    void clienteSenzaPrenotazioniRiceveElencoVuoto() throws Exception {
        mockMvc.perform(get("/api/v1/prenotazioni/mie").header(HttpHeaders.AUTHORIZATION, CLIENTE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void soloIlClientePuoConsultareLePrenotazioni() throws Exception {
        mockMvc.perform(get("/api/v1/prenotazioni/mie").header(HttpHeaders.AUTHORIZATION, GESTORE))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/prenotazioni/mie"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void gestoreMonitoraPrenotazioni() throws Exception {
        Long sessioneId = inserisciSessione(domani, 5);
        Long pConfermata = inserisciPrenotazione(sessioneId, 2L, "CONFERMATA");
        Long pAnnullata = inserisciPrenotazione(sessioneId, 3L, "ANNULLATA");

        when(userServiceClient.nomiPubblici(List.of(2L, 3L)))
                .thenReturn(List.of(
                        new UtenteNome(2L, "Mario", "Rossi"),
                        new UtenteNome(3L, "Luca", "Verdi")
                ));

        mockMvc.perform(get("/api/v1/sessioni/{id}/prenotazioni", sessioneId)
                        .header(HttpHeaders.AUTHORIZATION, GESTORE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sessioneId").value(sessioneId))
                .andExpect(jsonPath("$.capienza").value(5))
                .andExpect(jsonPath("$.postiOccupati").value(1))
                .andExpect(jsonPath("$.postiDisponibili").value(4))
                .andExpect(jsonPath("$.prenotazioni.length()").value(2))
                .andExpect(jsonPath("$.prenotazioni[0].prenotazioneId").value(pConfermata))
                .andExpect(jsonPath("$.prenotazioni[0].utenteId").value(2))
                .andExpect(jsonPath("$.prenotazioni[0].nome").value("Mario"))
                .andExpect(jsonPath("$.prenotazioni[0].cognome").value("Rossi"))
                .andExpect(jsonPath("$.prenotazioni[0].stato").value("CONFERMATA"))
                .andExpect(jsonPath("$.prenotazioni[1].prenotazioneId").value(pAnnullata))
                .andExpect(jsonPath("$.prenotazioni[1].utenteId").value(3))
                .andExpect(jsonPath("$.prenotazioni[1].nome").value("Luca"))
                .andExpect(jsonPath("$.prenotazioni[1].cognome").value("Verdi"))
                .andExpect(jsonPath("$.prenotazioni[1].stato").value("ANNULLATA"));
    }

    @Test
    void gestoreConsultaSessioneSenzaPrenotazioni() throws Exception {
        Long sessioneId = inserisciSessione(domani, 4);

        mockMvc.perform(get("/api/v1/sessioni/{id}/prenotazioni", sessioneId)
                        .header(HttpHeaders.AUTHORIZATION, GESTORE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sessioneId").value(sessioneId))
                .andExpect(jsonPath("$.capienza").value(4))
                .andExpect(jsonPath("$.postiOccupati").value(0))
                .andExpect(jsonPath("$.postiDisponibili").value(4))
                .andExpect(jsonPath("$.prenotazioni.length()").value(0));
    }

    @Test
    void clienteNonPuoMonitorarePrenotazioni() throws Exception {
        Long sessioneId = inserisciSessione(domani, 5);

        mockMvc.perform(get("/api/v1/sessioni/{id}/prenotazioni", sessioneId)
                        .header(HttpHeaders.AUTHORIZATION, CLIENTE))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/sessioni/{id}/prenotazioni", sessioneId))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void monitoraggioSessioneInesistenteOUserServiceNonDisponibile() throws Exception {
        mockMvc.perform(get("/api/v1/sessioni/{id}/prenotazioni", 999_999)
                        .header(HttpHeaders.AUTHORIZATION, GESTORE))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codice").value("RISORSA_NON_TROVATA"));

        Long sessioneId = inserisciSessione(domani, 5);
        inserisciPrenotazione(sessioneId, 2L, "CONFERMATA");
        when(userServiceClient.nomiPubblici(List.of(2L)))
                .thenThrow(new ServizioNonDisponibileException());

        mockMvc.perform(get("/api/v1/sessioni/{id}/prenotazioni", sessioneId)
                        .header(HttpHeaders.AUTHORIZATION, GESTORE))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.codice").value("SERVIZIO_DIPENDENTE_NON_DISPONIBILE"));
    }
}
