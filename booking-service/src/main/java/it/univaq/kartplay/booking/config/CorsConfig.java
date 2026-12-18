package it.univaq.kartplay.booking.config;

import java.net.URI;
import java.net.URISyntaxException;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Configurazione CORS delle API REST (docs/architecture.md).
 *
 * <p>Il frontend, servito da {@code http://localhost:8080}, chiama direttamente le API
 * del servizio. Il browser legge le risposte solo se provengono dall'origine esatta
 * indicata in {@code kartplay.cors.allowed-origin} (variabile {@code CORS_ALLOWED_ORIGIN}).
 * La regola vale solo per i percorsi {@code /api/**}; la credenziale viaggia
 * nell'intestazione {@code Authorization}, quindi i cookie non sono ammessi.
 *
 * <p>Il CORS non è un meccanismo di autorizzazione: autenticazione e permessi vanno
 * comunque verificati dal servizio.
 */
@Configuration
public class CorsConfig implements WebMvcConfigurer {

    private final String origineConsentita;

    public CorsConfig(@Value("${kartplay.cors.allowed-origin}") String origineConsentita) {
        this.origineConsentita = validaOrigine(origineConsentita);
    }

    /**
     * Accetta una sola origine nella forma {@code http(s)://host[:porta]}: niente liste
     * separate da virgole, caratteri jolly, percorsi (neanche "/" finale), parametri,
     * frammenti o credenziali. Un valore non valido blocca l'avvio del servizio.
     */
    static String validaOrigine(String valore) {
        if (valore == null || valore.isBlank()) {
            throw origineNonValida(valore, "valore vuoto");
        }
        String origine = valore.trim();
        if (origine.contains(",") || origine.contains("*") || origine.chars().anyMatch(Character::isWhitespace)) {
            throw origineNonValida(valore, "è ammessa una sola origine, senza caratteri jolly");
        }
        URI uri;
        try {
            uri = new URI(origine);
        } catch (URISyntaxException e) {
            throw origineNonValida(valore, "formato non valido");
        }
        String schema = uri.getScheme();
        boolean schemaValido = "http".equals(schema) || "https".equals(schema);
        boolean soloOrigine = uri.getRawPath() != null && uri.getRawPath().isEmpty()
                && uri.getRawQuery() == null && uri.getRawFragment() == null
                && uri.getRawUserInfo() == null;
        if (!schemaValido || uri.getHost() == null || !soloOrigine) {
            throw origineNonValida(valore, "serve la forma http(s)://host[:porta], senza percorso");
        }
        return origine;
    }

    private static IllegalStateException origineNonValida(String valore, String motivo) {
        return new IllegalStateException(
                "kartplay.cors.allowed-origin non valida (" + motivo + "): '" + valore + "'");
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOrigins(origineConsentita)
                .allowedMethods("GET", "POST", "PUT", "PATCH", "DELETE")
                .allowedHeaders("Authorization", "Content-Type")
                .allowCredentials(false)
                .maxAge(3600);
    }
}
