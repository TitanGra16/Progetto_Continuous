package it.univaq.kartplay.booking.datamodel;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

/**
 * Entità JPA che rappresenta un tracciato (tabella {@code tracciato} di {@code booking_db}).
 *
 * <p>Un tracciato non viene mai cancellato: quando non è più utilizzabile il campo
 * {@code attivo} diventa {@code false}, così lo storico resta disponibile.
 */
@Entity
@Table(name = "tracciato")
public class Tracciato {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "tracciato_id")
    private Long id;

    @Column(nullable = false, length = 150)
    private String nome;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String descrizione;

    @Column(name = "lunghezza_m", nullable = false)
    private int lunghezzaM;

    @Column(name = "capienza_massima", nullable = false)
    private int capienzaMassima;

    @Column(nullable = false)
    private boolean attivo;

    @Column(name = "data_creazione", nullable = false)
    private LocalDateTime dataCreazione;

    @Column(name = "data_modifica", nullable = false)
    private LocalDateTime dataModifica;

    /** Costruttore senza argomenti richiesto da JPA. */
    protected Tracciato() {
    }

    /** Crea un nuovo tracciato, subito attivo. */
    public Tracciato(String nome, String descrizione, int lunghezzaM, int capienzaMassima) {
        this.nome = nome;
        this.descrizione = descrizione;
        this.lunghezzaM = lunghezzaM;
        this.capienzaMassima = capienzaMassima;
        this.attivo = true;
        this.dataCreazione = LocalDateTime.now(ZoneOffset.UTC);
        this.dataModifica = this.dataCreazione;
    }

    /** Aggiorna i dati del tracciato; i valori {@code null} lasciano il campo com'è. */
    public void modifica(String nome, String descrizione, Integer lunghezzaM, Integer capienzaMassima) {
        if (nome != null) {
            this.nome = nome;
        }
        if (descrizione != null) {
            this.descrizione = descrizione;
        }
        if (lunghezzaM != null) {
            this.lunghezzaM = lunghezzaM;
        }
        if (capienzaMassima != null) {
            this.capienzaMassima = capienzaMassima;
        }
        this.dataModifica = LocalDateTime.now(ZoneOffset.UTC);
    }

    /** Toglie il tracciato dal catalogo senza cancellarlo. */
    public void disattiva() {
        this.attivo = false;
        this.dataModifica = LocalDateTime.now(ZoneOffset.UTC);
    }

    public Long getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public String getDescrizione() {
        return descrizione;
    }

    /** Restituisce la lunghezza del tracciato in metri. */
    public int getLunghezzaM() {
        return lunghezzaM;
    }

    /** Restituisce il numero massimo di piloti ammessi contemporaneamente. */
    public int getCapienzaMassima() {
        return capienzaMassima;
    }

    public boolean isAttivo() {
        return attivo;
    }
}
