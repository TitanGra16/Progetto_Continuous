package it.univaq.kartplay.booking.datamodel;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

/** Posto di un cliente in una sessione: una sola riga per cliente e sessione. */
@Entity
@Table(name = "prenotazione")
public class Prenotazione {

    public enum Stato {
        CONFERMATA,
        ANNULLATA
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "prenotazione_id")
    private Long id;

    @Column(name = "sessione_id", nullable = false)
    private Long sessioneId;

    @Column(name = "utente_id", nullable = false)
    private Long utenteId;

    @Enumerated(EnumType.STRING)
    @Column(name = "stato", nullable = false)
    private Stato stato;

    @Column(name = "data_creazione", nullable = false)
    private LocalDateTime dataCreazione;

    @Column(name = "data_modifica", nullable = false)
    private LocalDateTime dataModifica;

    protected Prenotazione() {
    }

    /** Crea una prenotazione già confermata. */
    public Prenotazione(Long sessioneId, Long utenteId) {
        this.sessioneId = sessioneId;
        this.utenteId = utenteId;
        this.stato = Stato.CONFERMATA;
        this.dataCreazione = LocalDateTime.now(ZoneOffset.UTC);
        this.dataModifica = this.dataCreazione;
    }

    /** Conferma di nuovo una prenotazione annullata. */
    public void riattiva() {
        this.stato = Stato.CONFERMATA;
        this.dataModifica = LocalDateTime.now(ZoneOffset.UTC);
    }

    public Long getId() {
        return id;
    }

    public Long getSessioneId() {
        return sessioneId;
    }

    public Long getUtenteId() {
        return utenteId;
    }

    public Stato getStato() {
        return stato;
    }

    public LocalDateTime getDataCreazione() {
        return dataCreazione;
    }

    public LocalDateTime getDataModifica() {
        return dataModifica;
    }
}
