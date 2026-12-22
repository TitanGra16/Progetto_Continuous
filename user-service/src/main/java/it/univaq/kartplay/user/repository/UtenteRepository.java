package it.univaq.kartplay.user.repository;

import it.univaq.kartplay.user.datamodel.Utente;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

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

    /**
     * Invalida atomicamente la sessione corrispondente all'hash SHA-256 indicato,
     * azzerando sia {@code hashCredenziale} sia {@code dataScadenzaSessione}.
     *
     * <p>Se nel frattempo un nuovo accesso ha sostituito il token, l'aggiornamento
     * non modifica alcuna riga e non revoca la sessione più recente.
     *
     * @param hash hash SHA-256 a 32 byte del token da revocare
     * @return numero di righe aggiornate ({@code 1} se revocata, {@code 0} se già assente o sostituita)
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
        UPDATE Utente u
        SET u.hashCredenziale = NULL,
            u.dataScadenzaSessione = NULL
        WHERE u.hashCredenziale = :hash
        """)
    int invalidaSessione(@Param("hash") byte[] hash);
}