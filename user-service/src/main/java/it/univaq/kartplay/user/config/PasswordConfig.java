package it.univaq.kartplay.user.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Configurazione del codificatore password per lo User Service.
 *
 * <p>Espone un {@link PasswordEncoder} basato su BCrypt per memorizzare
 * esclusivamente l'hash delle password e verificarle in fase di accesso.
 */
@Configuration
public class PasswordConfig {

    /**
     * Restituisce il bean {@link PasswordEncoder} basato su {@link BCryptPasswordEncoder}.
     *
     * @return codificatore BCrypt per hashing e verifica delle password
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}