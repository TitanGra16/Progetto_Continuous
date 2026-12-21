package it.univaq.kartplay.user.datamodel;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

/**
 * Entità JPA che rappresenta un utente registrato nel database {@code user_db}
 * (tabella {@code utente}).
 *
 * <p>Conserva esclusivamente l'hash BCrypt della password, mai la password in chiaro.
 * L'email è univoca e normalizzata dal servizio prima del salvataggio; tutte le date
 * sono memorizzate in UTC.
 */
@Entity
@Table(name = "utente")
public class Utente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "utente_id")
    private Long id;

    @Column(nullable = false, length = 100)
    private String nome;

    @Column(nullable = false, length = 100)
    private String cognome;

    @Column(nullable = false, unique = true, length = 254)
    private String email;

    @Column(name = "hash_password", nullable = false)
    private String hashPassword;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Ruolo ruolo;

    @Column(name = "data_creazione", nullable = false)
    private LocalDateTime dataCreazione;

    /** Costruttore senza argomenti richiesto da JPA. */
    protected Utente() {
    }

    /**
     * Crea un nuovo utente impostando automaticamente la data di creazione in UTC.
     *
     * @param nome nome dell'utente
     * @param cognome cognome dell'utente
     * @param email indirizzo email univoco dell'utente
     * @param hashPassword hash BCrypt della password
     * @param ruolo ruolo assegnato all'account
     */
    public Utente(String nome, String cognome, String email,
                  String hashPassword, Ruolo ruolo) {
        this.nome = nome;
        this.cognome = cognome;
        this.email = email;
        this.hashPassword = hashPassword;
        this.ruolo = ruolo;
        this.dataCreazione = LocalDateTime.now(ZoneOffset.UTC);
    }

    /**
     * Restituisce l'identificativo univoco dell'utente.
     *
     * @return identificativo generato dal database, oppure {@code null} se non ancora persistito
     */
    public Long getId() {
        return id;
    }

    /**
     * Restituisce il nome dell'utente.
     *
     * @return nome dell'utente
     */
    public String getNome() {
        return nome;
    }

    /**
     * Restituisce il cognome dell'utente.
     *
     * @return cognome dell'utente
     */
    public String getCognome() {
        return cognome;
    }

    /**
     * Restituisce l'indirizzo email dell'utente.
     *
     * @return indirizzo email dell'utente
     */
    public String getEmail() {
        return email;
    }

    /**
     * Restituisce il ruolo assegnato all'utente.
     *
     * @return ruolo dell'utente
     */
    public Ruolo getRuolo() {
        return ruolo;
    }

    /**
     * Restituisce data e ora di creazione dell'account in UTC.
     *
     * @return timestamp UTC di creazione dell'utente
     */
    public LocalDateTime getDataCreazione() {
        return dataCreazione;
    }

    /**
     * Restituisce l'hash BCrypt della password dell'utente.
     *
     * @return hash BCrypt della password dell'utente
     */
    public String getHashPassword() {
        return hashPassword;
    }
}