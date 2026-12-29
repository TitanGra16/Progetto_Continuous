package it.univaq.kartplay.booking.client;

import it.univaq.kartplay.booking.exception.NonAutenticatoException;
import it.univaq.kartplay.booking.exception.ServizioNonDisponibileException;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/** Chiamate del Booking Service alle API interne dello User Service. */
@Component
public class UserServiceClient {

    private static final Logger log = LoggerFactory.getLogger(UserServiceClient.class);
    private static final Duration TEMPO_MASSIMO = Duration.ofSeconds(3);

    private final RestClient restClient;

    public UserServiceClient(
            @Value("${kartplay.user-service.url}") String url,
            @Value("${kartplay.user-service.chiave}") String chiave) {
        HttpClient httpClient = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(TEMPO_MASSIMO)
                .build();
        JdkClientHttpRequestFactory richieste = new JdkClientHttpRequestFactory(httpClient);
        richieste.setReadTimeout(TEMPO_MASSIMO);

        this.restClient = RestClient.builder()
                .baseUrl(url)
                .requestFactory(richieste)
                .defaultHeader("X-Credenziale-Servizio", chiave)
                .build();
    }

    /**
     * Chiede allo User Service a chi appartiene la credenziale.
     *
     * @param credenziale token ricevuto nell'intestazione Authorization
     * @return utente e ruolo
     * @throws NonAutenticatoException se la credenziale non è valida o è scaduta
     * @throws ServizioNonDisponibileException se lo User Service non può verificarla
     */
    public SessioneUtente verificaSessione(String credenziale) {
        SessioneUtente sessione;
        try {
            sessione = restClient.post()
                    .uri("/api/v1/interno/autenticazione/verifica")
                    .body(Map.of("credenziale", credenziale))
                    .retrieve()
                    .body(SessioneUtente.class);
        } catch (HttpClientErrorException.Unauthorized e) {
            // Anche una chiave di servizio sbagliata dà 401, ma lì l'utente non c'entra.
            if (e.getResponseBodyAsString().contains("SERVIZIO_NON_AUTENTICATO")) {
                log.error("Lo User Service rifiuta la chiave del Booking Service: controllare BOOKING_SERVICE_INTERNAL_KEY");
                throw new ServizioNonDisponibileException();
            }
            throw new NonAutenticatoException();
        } catch (RestClientException e) {
            log.warn("Verifica della sessione non riuscita: {}", e.getMessage());
            throw new ServizioNonDisponibileException();
        }

        if (sessione == null || sessione.utenteId() == null || sessione.ruolo() == null) {
            throw new ServizioNonDisponibileException();
        }
        return sessione;
    }

    /**
     * Richiede allo User Service nome e cognome pubblici degli utenti indicati.
     *
     * @param utentiId elenco degli identificativi utente da risolvere
     * @return elenco dei nomi pubblici ricevuti dallo User Service
     * @throws ServizioNonDisponibileException se lo User Service non risponde o restituisce una risposta non valida
     */
    public List<UtenteNome> nomiPubblici(List<Long> utentiId) {
        if (utentiId.isEmpty()) {
            return List.of();
        }

        UtenteNome[] utenti;
        try {
            utenti = restClient.post()
                    .uri("/api/v1/interno/utenti/nomi-pubblici")
                    .body(Map.of("utentiId", utentiId))
                    .retrieve()
                    .body(UtenteNome[].class);
        } catch (RestClientException e) {
            log.warn("Recupero dei nomi pubblici non riuscito: {}", e.getMessage());
            throw new ServizioNonDisponibileException();
        }

        if (utenti == null) {
            throw new ServizioNonDisponibileException();
        }

        return List.of(utenti);
    }
}
