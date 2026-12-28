package it.univaq.kartplay.race.client;

import it.univaq.kartplay.race.exception.ServizioNonDisponibileException;
import java.net.http.HttpClient;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class BookingServiceClient {
    private final RestClient client;

    public BookingServiceClient(@Value("${kartplay.booking-service.url}") String url,
                                @Value("${kartplay.race.chiave}") String chiave) {
        Duration limite = Duration.ofSeconds(3);
        HttpClient http = HttpClient.newBuilder().connectTimeout(limite)
                .version(HttpClient.Version.HTTP_1_1).build();
        var factory = new JdkClientHttpRequestFactory(http);
        factory.setReadTimeout(limite);
        client = RestClient.builder().baseUrl(url).requestFactory(factory)
                .defaultHeader("X-Credenziale-Servizio", chiave).build();
    }

    public List<GaraBooking> gare(Long tracciatoId, Instant da, Instant a) {
        GaraBooking[] gare;
        try {
            gare = client.get().uri(uri -> {
                uri.path("/api/v1/interno/gare");
                if (tracciatoId != null) uri.queryParam("tracciatoId", tracciatoId);
                if (da != null) uri.queryParam("da", da);
                if (a != null) uri.queryParam("a", a);
                return uri.build();
            }).retrieve().body(GaraBooking[].class);
        } catch (RestClientException e) {
            throw new ServizioNonDisponibileException();
        }
        if (gare == null) throw new ServizioNonDisponibileException();
        for (GaraBooking gara : gare) {
            if (gara == null || !gara.valida()) {
                throw new ServizioNonDisponibileException();
            }
        }
        return Arrays.asList(gare);
    }
}
