package it.univaq.kartplay.booking.config;

import it.univaq.kartplay.booking.client.SessioneUtente;
import it.univaq.kartplay.booking.client.UserServiceClient;
import it.univaq.kartplay.booking.exception.NonAutenticatoException;
import it.univaq.kartplay.booking.exception.ServizioNonDisponibileException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.HandlerExceptionResolver;

/**
 * Riconosce l'utente dall'intestazione {@code Authorization: Bearer ...}, chiedendo
 * conferma allo User Service. Senza intestazione la richiesta prosegue come visitatore.
 */
public class AutenticazioneFilter extends OncePerRequestFilter {

    private static final String PREFISSO = "Bearer ";

    private final UserServiceClient userServiceClient;
    private final HandlerExceptionResolver gestoreErrori;

    public AutenticazioneFilter(UserServiceClient userServiceClient, HandlerExceptionResolver gestoreErrori) {
        this.userServiceClient = userServiceClient;
        this.gestoreErrori = gestoreErrori;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest richiesta, HttpServletResponse risposta, FilterChain catena)
            throws ServletException, IOException {
        String intestazione = richiesta.getHeader(HttpHeaders.AUTHORIZATION);

        if (intestazione != null) {
            try {
                autentica(intestazione);
            } catch (NonAutenticatoException | ServizioNonDisponibileException e) {
                // I filtri vengono prima dei controller: l'errore va passato a GestoreEccezioni.
                gestoreErrori.resolveException(richiesta, risposta, null, e);
                return;
            }
        }
        catena.doFilter(richiesta, risposta);
    }

    private void autentica(String intestazione) {
        if (!intestazione.startsWith(PREFISSO) || intestazione.substring(PREFISSO.length()).isBlank()) {
            throw new NonAutenticatoException();
        }
        SessioneUtente sessione = userServiceClient.verificaSessione(intestazione.substring(PREFISSO.length()).strip());

        SecurityContext contesto = SecurityContextHolder.createEmptyContext();
        contesto.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                sessione.utenteId(), null, AuthorityUtils.createAuthorityList("ROLE_" + sessione.ruolo())));
        SecurityContextHolder.setContext(contesto);
    }
}
