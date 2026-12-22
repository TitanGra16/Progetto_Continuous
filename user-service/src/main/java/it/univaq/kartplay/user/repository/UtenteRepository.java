package it.univaq.kartplay.user.repository;

import it.univaq.kartplay.user.datamodel.Utente;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Repository Spring Data JPA per l'accesso e la persistenza degli account {@link Utente}.
 */
public interface UtenteRepository extends JpaRepository<Utente, Long> {

    /**
     * Verifica se nel database esiste già un utente registrato con l'indirizzo email indicato.
     *
     * @param email indirizzo email da cercare (normalizzato in minuscolo)
     * @return {@code true} se esiste già un utente con quella email, {@code false} altrimenti
     */
    boolean existsByEmail(String email);

    /**
     * Cerca un utente a partire dal suo indirizzo email normalizzato.
     *
     * @param email indirizzo email da cercare (normalizzato in minuscolo)
     * @return {@link Optional} contenente l'utente trovato, oppure vuoto se inesistente
     */
    Optional<Utente> findByEmail(String email);

    /**
     * Cerca l'utente titolare della sessione attiva associata all'hash SHA-256 del token.
     *
     * @param hashCredenziale hash SHA-256 a 32 byte del token opaco di sessione
     * @return {@link Optional} contenente l'utente trovato, oppure vuoto se inesistente
     */
    Optional<Utente> findByHashCredenziale(byte[] hashCredenziale);
}