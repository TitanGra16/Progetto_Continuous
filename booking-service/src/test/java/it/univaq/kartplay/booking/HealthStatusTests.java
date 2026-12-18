package it.univaq.kartplay.booking;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.boot.health.contributor.Status;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Verifica come /actuator/health riflette uno stato non sano.
 *
 * <p>Un indicatore di prova, presente solo nei test, impone lo stato complessivo.
 * DOWN e OUT_OF_SERVICE rispondono 503 e non riportano "status":"UP". Altri stati,
 * come UNKNOWN, rispondono invece 200: per questo il HEALTHCHECK del Dockerfile
 * controlla il valore "status":"UP" e non solo il codice HTTP.
 */
@SpringBootTest
@AutoConfigureMockMvc
class HealthStatusTests {

    @TestConfiguration
    static class IndicatoreDiProva {

        @Bean
        AtomicReference<Status> statoImposto() {
            return new AtomicReference<>(Status.UP);
        }

        @Bean
        HealthIndicator indicatoreDiProva(AtomicReference<Status> statoImposto) {
            return () -> Health.status(statoImposto.get()).build();
        }
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AtomicReference<Status> statoImposto;

    @AfterEach
    void ripristina() {
        statoImposto.set(Status.UP);
    }

    @Test
    void statoDownRisponde503() throws Exception {
        statoImposto.set(Status.DOWN);
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value("DOWN"))
                .andExpect(jsonPath("$.components").doesNotExist());
    }

    @Test
    void statoFuoriServizioRisponde503() throws Exception {
        statoImposto.set(Status.OUT_OF_SERVICE);
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value("OUT_OF_SERVICE"));
    }
}
