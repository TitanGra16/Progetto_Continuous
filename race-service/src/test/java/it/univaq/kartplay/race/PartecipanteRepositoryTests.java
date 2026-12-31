package it.univaq.kartplay.race;

import static org.assertj.core.api.Assertions.assertThat;

import it.univaq.kartplay.race.repository.PartecipanteRepository;
import it.univaq.kartplay.race.repository.PartecipanteRepository.Iscritto;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class PartecipanteRepositoryTests {
    @Autowired JdbcTemplate jdbc;
    @Autowired PartecipanteRepository repository;

    @Test
    void soloConfermatiDellaGaraConOSenzaTempo() {
        jdbc.update("INSERT INTO gara_riferimento (gara_id) VALUES (7), (8)");
        jdbc.update("""
                INSERT INTO iscrizione (iscrizione_id, gara_id, utente_id, stato, data_creazione, data_modifica)
                VALUES (1, 7, 11, 'CONFERMATA', NOW(), NOW()),
                       (2, 7, 12, 'ANNULLATA', NOW(), NOW()),
                       (3, 7, 13, 'CONFERMATA', NOW(), NOW()),
                       (4, 8, 14, 'CONFERMATA', NOW(), NOW())
                """);
        jdbc.update("""
                INSERT INTO risultato (iscrizione_id, tempo_migliore_ms, data_creazione, data_modifica)
                VALUES (3, 60701, NOW(), NOW())
                """);

        assertThat(repository.confermati(7)).containsExactly(
                new Iscritto(1, 11, null), new Iscritto(3, 13, 60701L));

        jdbc.update("UPDATE iscrizione SET stato = 'ANNULLATA' WHERE gara_id = 7");
        assertThat(repository.confermati(7)).isEmpty();
    }
}
