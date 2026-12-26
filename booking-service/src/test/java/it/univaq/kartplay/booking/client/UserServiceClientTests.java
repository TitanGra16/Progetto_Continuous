package it.univaq.kartplay.booking.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sun.net.httpserver.HttpServer;
import it.univaq.kartplay.booking.exception.NonAutenticatoException;
import it.univaq.kartplay.booking.exception.ServizioNonDisponibileException;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Prova le chiamate allo User Service con un piccolo server HTTP al suo posto. */
class UserServiceClientTests {

    private HttpServer server;
    private UserServiceClient client;
    private int stato;
    private String corpo;
    private String chiaveRicevuta;
    private String corpoRicevuto;

    @BeforeEach
    void avviaServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/api/v1/interno/autenticazione/verifica", scambio -> {
            chiaveRicevuta = scambio.getRequestHeaders().getFirst("X-Credenziale-Servizio");
            corpoRicevuto = new String(scambio.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            byte[] risposta = corpo.getBytes(StandardCharsets.UTF_8);
            scambio.getResponseHeaders().add("Content-Type", "application/json");
            scambio.sendResponseHeaders(stato, risposta.length);
            scambio.getResponseBody().write(risposta);
            scambio.close();
        });
        server.start();
        client = new UserServiceClient("http://127.0.0.1:" + server.getAddress().getPort(), "chiave-booking");
    }

    @AfterEach
    void fermaServer() {
        server.stop(0);
    }

    private void rispondi(int stato, String corpo) {
        this.stato = stato;
        this.corpo = corpo;
    }

    @Test
    void sessioneValidaRestituisceUtenteERuolo() {
        rispondi(200, """
                {"utenteId": 7, "ruolo": "GESTORE", "dataScadenza": "2026-12-23T20:00:00Z"}
                """);

        assertThat(client.verificaSessione("token")).isEqualTo(new SessioneUtente(7L, "GESTORE"));
        assertThat(chiaveRicevuta).isEqualTo("chiave-booking");
        assertThat(corpoRicevuto).isEqualTo("{\"credenziale\":\"token\"}");
    }

    @Test
    void sessioneScadutaNonAutenticaLUtente() {
        rispondi(401, "{\"codice\": \"NON_AUTENTICATO\"}");

        assertThatThrownBy(() -> client.verificaSessione("token")).isInstanceOf(NonAutenticatoException.class);
    }

    @Test
    void chiaveDiServizioRifiutataNonEColpaDellUtente() {
        rispondi(401, "{\"codice\": \"SERVIZIO_NON_AUTENTICATO\"}");

        assertThatThrownBy(() -> client.verificaSessione("token"))
                .isInstanceOf(ServizioNonDisponibileException.class);
    }

    @Test
    void erroreDelloUserServiceNonAutorizza() {
        rispondi(500, "{}");

        assertThatThrownBy(() -> client.verificaSessione("token"))
                .isInstanceOf(ServizioNonDisponibileException.class);
    }

    @Test
    void userServiceSpentoNonAutorizza() {
        server.stop(0);

        assertThatThrownBy(() -> client.verificaSessione("token"))
                .isInstanceOf(ServizioNonDisponibileException.class);
    }
}
