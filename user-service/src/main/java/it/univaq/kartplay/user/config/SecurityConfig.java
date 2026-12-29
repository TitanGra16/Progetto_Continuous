package it.univaq.kartplay.user.config;

import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

/**
 * Configurazione di Spring Security per lo User Service.
 *
 * <p>Imposta un modello stateless senza login HTML né HTTP Basic, mantenendo attiva
 * la configurazione CORS definita in {@link CorsConfig} anche sulle risposte gestite
 * dai filtri di sicurezza. Consente esplicitamente soltanto gli endpoint di autenticazione,
 * verifica interna e health check, negando qualsiasi altro percorso non ancora configurato.
 */
@Configuration
public class SecurityConfig {

    /**
     * Definisce la catena dei filtri di sicurezza HTTP dello User Service.
     *
     * @param http builder della configurazione HTTP di Spring Security
     * @return catena di filtri configurata
     * @throws Exception in caso di errore durante la costruzione della catena di sicurezza
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
                .cors(Customizer.withDefaults())
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.POST,
                                "/api/v1/autenticazione/registrazione",
                                "/api/v1/autenticazione/accesso",
                                "/api/v1/autenticazione/uscita",
                                "/api/v1/interno/autenticazione/verifica",
                                "/api/v1/interno/utenti/nomi-pubblici"
                        ).permitAll()
                        // Actuator espone solo /actuator/health (application.properties);
                        // consentire GET /actuator/** permette agli altri percorsi non esposti di restituire 404.
                        .requestMatchers(HttpMethod.GET, "/actuator/**").permitAll()
                        .anyRequest().denyAll()
                )
                .build();
    }

    /**
     * Fornisce la stessa configurazione CORS di {@link CorsConfig} al filtro di Spring Security,
     * così le intestazioni CORS vengono applicate correttamente anche sulle risposte di errore
     * (es. {@code 401}/{@code 403}) e sulle richieste semplici prima dell'autorizzazione.
     *
     * @param origineConsentita origine del frontend da {@code kartplay.cors.allowed-origin}
     * @return sorgente di configurazione CORS per i percorsi {@code /api/**}
     */
    @Bean
    public CorsConfigurationSource corsConfigurationSource(
            @Value("${kartplay.cors.allowed-origin}") String origineConsentita) {
        CorsConfiguration configurazione = new CorsConfiguration();
        configurazione.setAllowedOrigins(List.of(CorsConfig.validaOrigine(origineConsentita)));
        configurazione.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE"));
        configurazione.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        configurazione.setAllowCredentials(false);
        configurazione.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource sorgente = new UrlBasedCorsConfigurationSource();
        sorgente.registerCorsConfiguration("/api/**", configurazione);
        return sorgente;
    }

    /**
     * Disabilita l'utente di default con password casuale generato automaticamente
     * da Spring Boot Security, non utilizzato dallo User Service.
     *
     * @return servizio utenti che rifiuta qualsiasi caricamento predefinito
     */
    @Bean
    public UserDetailsService userDetailsService() {
        return username -> {
            throw new UsernameNotFoundException(username);
        };
    }
}
