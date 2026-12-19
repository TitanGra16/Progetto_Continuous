package it.univaq.kartplay.booking.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MockMvc;

/** Verifica che le API accettino richieste CORS solo dall'origine del frontend. */
@SpringBootTest
@AutoConfigureMockMvc
class CorsConfigTests {

    private static final String FRONTEND = "http://localhost:8080";

    @Autowired
    private MockMvc mockMvc;

    @Test
    void preflightDalFrontendConsentito() throws Exception {
        mockMvc.perform(options("/api/v1/prova")
                        .header(HttpHeaders.ORIGIN, FRONTEND)
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "authorization, content-type"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, FRONTEND))
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_METHODS, "GET,POST,PUT,PATCH,DELETE"))
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_HEADERS, "authorization, content-type"))
                .andExpect(header().doesNotExist(HttpHeaders.ACCESS_CONTROL_ALLOW_CREDENTIALS));
    }

    @Test
    void preflightDaAltraOrigineRifiutato() throws Exception {
        mockMvc.perform(options("/api/v1/prova")
                        .header(HttpHeaders.ORIGIN, "http://sito-esterno.example")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET"))
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN));
    }

    @Test
    void richiestaSempliceDalFrontendRiceveIntestazioneCors() throws Exception {
        mockMvc.perform(get("/api/v1/prova").header(HttpHeaders.ORIGIN, FRONTEND))
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, FRONTEND));
    }

    @Test
    void origineValidaAccettata() {
        assertThat(CorsConfig.validaOrigine("http://localhost:8080")).isEqualTo("http://localhost:8080");
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "*",
        "http://localhost:8080,http://localhost:9090",
        "localhost:8080",
        "http://localhost:8080/"
    })
    void origineNonValidaRifiutata(String origine) {
        assertThatThrownBy(() -> CorsConfig.validaOrigine(origine))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("kartplay.cors.allowed-origin non valida");
    }
}
