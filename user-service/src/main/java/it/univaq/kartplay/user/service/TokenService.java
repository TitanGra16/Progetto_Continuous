package it.univaq.kartplay.user.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import org.springframework.stereotype.Service;

/**
 * Servizio per la generazione dei token opachi di sessione e il calcolo del relativo
 * hash SHA-256 memorizzato su database.
 *
 * <p>Il token viene generato con {@link SecureRandom} (256 bit di entropia, codificato
 * in Base64 URL-safe senza padding) e consegnato al client una sola volta; lo User Service
 * conserva esclusivamente il suo digest SHA-256 a 32 byte.
 */
@Service
public class TokenService {

    private static final int LUNGHEZZA_TOKEN_BYTE = 32;

    private final SecureRandom secureRandom = new SecureRandom();

    /**
     * Genera un nuovo token opaco casuale adatto all'intestazione {@code Authorization: Bearer}.
     *
     * @return token casuale codificato in Base64 URL-safe senza padding
     */
    public String generaToken() {
        byte[] bytes = new byte[LUNGHEZZA_TOKEN_BYTE];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    /**
     * Calcola l'hash SHA-256 a 32 byte del token indicato.
     *
     * @param token token opaco in chiaro
     * @return array di 32 byte contenente il digest SHA-256
     * @throws IllegalArgumentException se il token è {@code null} o vuoto
     */
    public byte[] calcolaHash(String token) {
        if (token == null || token.isBlank()) {
            throw new IllegalArgumentException("Token mancante");
        }
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return digest.digest(token.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("Algoritmo SHA-256 non disponibile", e);
        }
    }
}
