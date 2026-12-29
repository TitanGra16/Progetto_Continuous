package it.univaq.kartplay.booking.service;

import static org.assertj.core.api.Assertions.assertThat;

import it.univaq.kartplay.booking.datamodel.OccupazioneTracciato;
import it.univaq.kartplay.booking.datamodel.OccupazioneTracciato.TipoOccupazione;
import it.univaq.kartplay.booking.datamodel.Sessione;
import it.univaq.kartplay.booking.datamodel.Tracciato;
import it.univaq.kartplay.booking.exception.PrenotazioneRifiutataException;
import it.univaq.kartplay.booking.repository.OccupazioneTracciatoRepository;
import it.univaq.kartplay.booking.repository.SessioneRepository;
import it.univaq.kartplay.booking.repository.TracciatoRepository;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.stream.LongStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.RepeatedTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Verifica su MySQL le prenotazioni contemporanee della stessa sessione (TA-02.03).
 *
 * <p>Il test non è {@code @Transactional}: ogni richiesta deve avere la propria transazione
 * e vedere i dati già salvati. Per questo i dati di prova vengono cancellati alla fine.
 */
@SpringBootTest
class PrenotazioneConcorrenzaTests {

    private static final int RIPETIZIONI = 5;
    private static final String CONFERMATA = "CONFERMATA";

    @Autowired
    private PrenotazioneService prenotazioneService;

    @Autowired
    private TracciatoRepository tracciatoRepository;

    @Autowired
    private OccupazioneTracciatoRepository occupazioneRepository;

    @Autowired
    private SessioneRepository sessioneRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private Tracciato tracciato;
    private OccupazioneTracciato occupazione;
    private Sessione sessione;

    /** Salva una sessione di domani, su un nuovo tracciato, con i posti indicati. */
    private void creaSessione(int capienza) {
        LocalDateTime domani = LocalDateTime.now(ZoneOffset.UTC).plusDays(1).withNano(0);
        tracciato = tracciatoRepository.save(new Tracciato("Circuito", "Descrizione", 1200, 12));
        occupazione = occupazioneRepository.save(new OccupazioneTracciato(
                tracciato.getId(), TipoOccupazione.SESSIONE, domani, domani.plusMinutes(30), capienza));
        sessione = sessioneRepository.save(new Sessione(occupazione.getOccupazioneId()));
    }

    @AfterEach
    void cancellaDati() {
        jdbcTemplate.update("DELETE FROM prenotazione WHERE sessione_id = ?", sessione.getId());
        sessioneRepository.delete(sessione);
        occupazioneRepository.delete(occupazione);
        tracciatoRepository.delete(tracciato);
    }

    /**
     * Invia una richiesta per ogni utente, tutte nello stesso istante.
     *
     * @return per ogni richiesta {@code CONFERMATA} oppure il codice del rifiuto
     */
    private List<String> prenotaInsieme(List<Long> utenti) throws Exception {
        CountDownLatch pronti = new CountDownLatch(utenti.size());
        CountDownLatch via = new CountDownLatch(1);
        ExecutorService esecutore = Executors.newFixedThreadPool(utenti.size());
        try {
            List<Future<String>> richieste = new ArrayList<>();
            for (Long utenteId : utenti) {
                richieste.add(esecutore.submit(() -> {
                    pronti.countDown();
                    via.await();
                    try {
                        return prenotazioneService.prenota(sessione.getId(), utenteId)
                                .prenotazione().stato().name();
                    } catch (PrenotazioneRifiutataException e) {
                        return e.getCodice();
                    }
                }));
            }
            assertThat(pronti.await(10, TimeUnit.SECONDS)).isTrue();
            via.countDown();

            List<String> esiti = new ArrayList<>();
            for (Future<String> richiesta : richieste) {
                // Un errore imprevisto, per esempio un deadlock, fa fallire il test.
                esiti.add(richiesta.get(30, TimeUnit.SECONDS));
            }
            return esiti;
        } finally {
            esecutore.shutdownNow();
        }
    }

    private static List<Long> clientiDiversi(int numero) {
        return LongStream.rangeClosed(1, numero).boxed().toList();
    }

    private void verificaEsiti(List<String> esiti, int confermate, String codiceRifiuto) {
        assertThat(esiti).filteredOn(CONFERMATA::equals).hasSize(confermate);
        assertThat(esiti).filteredOn(codiceRifiuto::equals).hasSize(esiti.size() - confermate);
    }

    private void verificaPrenotazioniSalvate(int numero) {
        assertThat(jdbcTemplate.queryForList(
                "SELECT stato FROM prenotazione WHERE sessione_id = ?", String.class, sessione.getId()))
                .hasSize(numero)
                .containsOnly(CONFERMATA);
    }

    @RepeatedTest(RIPETIZIONI)
    void unSoloClienteOttieneLUltimoPosto() throws Exception {
        creaSessione(3);
        prenotazioneService.prenota(sessione.getId(), 101L);
        prenotazioneService.prenota(sessione.getId(), 102L);

        verificaEsiti(prenotaInsieme(clientiDiversi(10)), 1, "POSTI_ESAURITI");
        verificaPrenotazioniSalvate(3);
    }

    @RepeatedTest(RIPETIZIONI)
    void loStessoClienteNonCreaDuplicati() throws Exception {
        creaSessione(12);

        verificaEsiti(prenotaInsieme(Collections.nCopies(10, 1L)), 1, "PRENOTAZIONE_ATTIVA_ESISTENTE");
        verificaPrenotazioniSalvate(1);
    }

    @RepeatedTest(RIPETIZIONI)
    void laCapienzaNonVieneMaiSuperata() throws Exception {
        creaSessione(5);

        verificaEsiti(prenotaInsieme(clientiDiversi(20)), 5, "POSTI_ESAURITI");
        verificaPrenotazioniSalvate(5);
    }
}
