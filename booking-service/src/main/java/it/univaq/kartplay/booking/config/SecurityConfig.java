package it.univaq.kartplay.booking.config;

import it.univaq.kartplay.booking.client.UserServiceClient;
import it.univaq.kartplay.booking.exception.NonAutenticatoException;
import java.util.List;
import org.springframework.beans.factory.annotation.Qualifier;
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
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.servlet.HandlerExceptionResolver;

/**
 * Permessi delle API del Booking Service.
 *
 * <p>Ogni nuovo endpoint va aggiunto qui: i percorsi non elencati sono negati.
 */
@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            UserServiceClient userServiceClient,
            @Qualifier("handlerExceptionResolver") HandlerExceptionResolver gestoreErrori) throws Exception {
        return http
                .cors(Customizer.withDefaults())
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .addFilterBefore(new AutenticazioneFilter(userServiceClient, gestoreErrori),
                        AnonymousAuthenticationFilter.class)
                .authorizeHttpRequests(auth -> auth
                        // Il controller interno verifica la credenziale di Race, non la sessione utente.
                        .requestMatchers(HttpMethod.GET, "/api/v1/interno/gare").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/tracciati", "/api/v1/tracciati/*").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/tracciati").hasRole("GESTORE")
                        .requestMatchers(HttpMethod.PATCH, "/api/v1/tracciati/*").hasRole("GESTORE")
                        .requestMatchers(HttpMethod.DELETE, "/api/v1/tracciati/*").hasRole("GESTORE")
                        .requestMatchers(HttpMethod.DELETE, "/api/v1/prenotazioni/*").hasRole("CLIENTE")
                        .requestMatchers(HttpMethod.GET, "/api/v1/sessioni").hasAnyRole("CLIENTE", "GESTORE")
                        .requestMatchers(HttpMethod.POST, "/api/v1/sessioni").hasRole("GESTORE")
                        .requestMatchers(HttpMethod.POST, "/api/v1/sessioni/*/prenotazioni").hasRole("CLIENTE")
                        .requestMatchers(HttpMethod.GET, "/api/v1/sessioni/*/prenotazioni").hasRole("GESTORE")
                        .requestMatchers(HttpMethod.GET, "/api/v1/prenotazioni/mie").hasRole("CLIENTE")
                        .requestMatchers(HttpMethod.GET, "/api/v1/gare").hasRole("GESTORE")
                        .requestMatchers(HttpMethod.POST, "/api/v1/gare").hasRole("GESTORE")
                        // È esposto solo /actuator/health, gli altri percorsi rispondono 404.
                        .requestMatchers(HttpMethod.GET, "/actuator/**").permitAll()
                        .anyRequest().denyAll()
                )
                .exceptionHandling(errori -> errori
                        .authenticationEntryPoint((richiesta, risposta, e) ->
                                gestoreErrori.resolveException(richiesta, risposta, null, new NonAutenticatoException()))
                        .accessDeniedHandler((richiesta, risposta, e) ->
                                gestoreErrori.resolveException(richiesta, risposta, null, e))
                )
                .build();
    }

    /** Applica le regole di {@link CorsConfig} anche alle risposte 401, 403 e 503 dei filtri. */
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

    /** Evita l'utente predefinito di Spring Boot: gli account sono solo nello User Service. */
    @Bean
    public UserDetailsService userDetailsService() {
        return username -> {
            throw new UsernameNotFoundException(username);
        };
    }
}
