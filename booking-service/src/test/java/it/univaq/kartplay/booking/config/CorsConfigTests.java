package it.univaq.kartplay.booking.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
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
    void corsConsenteSoloOrigineFrontend() throws Exception {
        mockMvc.perform(options("/api/v1/prova")
                        .header(HttpHeaders.ORIGIN, FRONTEND)
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "authorization, content-type"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, FRONTEND))
                .andExpect(header().doesNotExist(HttpHeaders.ACCESS_CONTROL_ALLOW_CREDENTIALS));

        mockMvc.perform(get("/api/v1/prova").header(HttpHeaders.ORIGIN, FRONTEND))
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, FRONTEND));

        mockMvc.perform(options("/api/v1/prova")
                        .header(HttpHeaders.ORIGIN, "http://sito-esterno.example")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET"))
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN));
    }

    @Test
    void validaOrigineAccettaSoloOrigineEsatta() {
        assertThat(CorsConfig.validaOrigine(FRONTEND)).isEqualTo(FRONTEND);
        assertThatThrownBy(() -> CorsConfig.validaOrigine("*")).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> CorsConfig.validaOrigine(FRONTEND + "/")).isInstanceOf(IllegalStateException.class);
    }
}
