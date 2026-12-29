package it.univaq.kartplay.race;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.sun.net.httpserver.HttpServer;
import it.univaq.kartplay.race.client.BookingServiceClient;
import it.univaq.kartplay.race.exception.ServizioNonDisponibileException;
import java.net.InetSocketAddress;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

class BookingServiceClientTests {
    @Test
    void inviaCredenzialeInternaESegnalaBookingNonDisponibile() throws Exception {
        var credenziale = new AtomicReference<String>();
        var booking = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        booking.createContext("/api/v1/interno/gare", richiesta -> {
            try (richiesta) {
                credenziale.set(richiesta.getRequestHeaders().getFirst("X-Credenziale-Servizio"));
                richiesta.sendResponseHeaders(503, -1);
            }
        });
        booking.start();
        try {
            String url = "http://127.0.0.1:" + booking.getAddress().getPort();
            var client = new BookingServiceClient(url, "chiave-test");
            assertThrows(ServizioNonDisponibileException.class, () -> client.gare(null, null, null));
            assertEquals("chiave-test", credenziale.get());
        } finally {
            booking.stop(0);
        }
    }
}
