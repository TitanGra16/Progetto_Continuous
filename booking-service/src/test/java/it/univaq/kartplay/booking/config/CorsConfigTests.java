package it.univaq.kartplay.booking.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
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
    void preflightConMetodoNonPrevistoRifiutato() throws Exception {
        mockMvc.perform(options("/api/v1/prova")
                        .header(HttpHeaders.ORIGIN, FRONTEND)
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "TRACE"))
                .andExpect(status().isForbidden());
    }

    @Test
    void preflightConIntestazioneNonPrevistaRifiutato() throws Exception {
        mockMvc.perform(options("/api/v1/prova")
                        .header(HttpHeaders.ORIGIN, FRONTEND)
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "x-intestazione-sconosciuta"))
                .andExpect(status().isForbidden());
    }

    @Test
    void richiestaSempliceDalFrontendRiceveIntestazioneCors() throws Exception {
        mockMvc.perform(get("/api/v1/prova").header(HttpHeaders.ORIGIN, FRONTEND))
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, FRONTEND));
    }

    @Test
    void percorsiFuoriDaApiSenzaCors() throws Exception {
        mockMvc.perform(get("/actuator/health").header(HttpHeaders.ORIGIN, FRONTEND))
                .andExpect(header().doesNotExist(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN));
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "http://localhost:8080",
        "https://kartplay.example",
        "http://127.0.0.1:8080",
        "  http://localhost:8080  "
    })
    void origineSingolaValidaAccettata(String origine) {
        assertThat(CorsConfig.validaOrigine(origine)).isEqualTo(origine.trim());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {
        " ",
        "*",
        "http://*.example",
        "http://localhost:8080,http://localhost:9090",
        "http://localhost:8080 http://localhost:9090",
        "localhost:8080",
        "//localhost:8080",
        "ftp://localhost:8080",
        "file:///etc/passwd",
        "http://localhost:8080/",
        "http://localhost:8080/api",
        "http://localhost:8080?a=1",
        "http://localhost:8080#x",
        "http://utente:segreto@localhost:8080",
        "http://",
        "non un indirizzo"
    })
    void origineNonValidaRifiutata(String origine) {
        assertThatThrownBy(() -> CorsConfig.validaOrigine(origine))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("kartplay.cors.allowed-origin non valida");
    }
}
