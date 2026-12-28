package it.univaq.kartplay.booking.datamodel;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

/** Entità JPA che rappresenta una gara configurata dal gestore. */
@Entity
@Table(name = "gara")
public class Gara {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "gara_id")
    private Long id;

    @Column(name = "nome", nullable = false, length = 150)
    private String nome;

    @Column(name = "occupazione_id", nullable = false)
    private Long occupazioneId;

    @Column(name = "data_creazione", nullable = false)
    private LocalDateTime dataCreazione;

    @Column(name = "data_modifica", nullable = false)
    private LocalDateTime dataModifica;

    protected Gara() {
    }

    /** Crea una nuova gara. */
    public Gara(String nome, Long occupazioneId) {
        this.nome = nome;
        this.occupazioneId = occupazioneId;
        this.dataCreazione = LocalDateTime.now(ZoneOffset.UTC);
        this.dataModifica = this.dataCreazione;
    }

    /** Crea una nuova gara con una data di modifica specificata. */
    public Gara(String nome, Long occupazioneId, LocalDateTime dataModifica) {
        this.nome = nome;
        this.occupazioneId = occupazioneId;
        this.dataCreazione = LocalDateTime.now(ZoneOffset.UTC);
        this.dataModifica = this.dataCreazione;
    }

    public String getNome() {
        return nome;
    }

    public Long getId() {
        return id;
    }

    public Long getOccupazioneId() {
        return occupazioneId;
    }

    public LocalDateTime getDataCreazione() {
        return dataCreazione;
    }

    public LocalDateTime getDataModifica() {
        return dataModifica;
    }
}