package it.univaq.kartplay.booking.datamodel;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

/** Entità JPA che rappresenta una sessione configurata dal gestore. */
@Entity
@Table(name = "sessione")
public class Sessione {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "sessione_id")
    private Long id;

    @Column(name = "occupazione_id", nullable = false)
    private Long occupazioneId;

    @Column(name = "data_creazione", nullable = false)
    private LocalDateTime dataCreazione;

    protected Sessione() {
    }

    /** Crea la sessione associandola alla sua occupazione del tracciato. */
    public Sessione(Long occupazioneId) {
        this.occupazioneId = occupazioneId;
        this.dataCreazione = LocalDateTime.now(ZoneOffset.UTC);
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
}
