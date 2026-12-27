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

@Entity
@Table(name = "occupazione_tracciato")
public class OccupazioneTracciato {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(nullable = false, name = "occupazione_id")
    private Long occupazione_id;

    @Column(nullable = false, name = "tracciato_id")
    private Long tracciato_id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, name = "tipo_occupazione")
    private TipoOccupazione tipo_occupazione;

    public enum TipoOccupazione {
        SESSIONE,
        GARA
    }

    @Column(nullable = false, name = "data_ora_inizio")
    private LocalDateTime data_ora_inizio;

    @Column(nullable = false, name = "data_ora_fine")
    private LocalDateTime data_ora_fine;

    @Column(nullable = false, name = "capienza_richiesta")
    private int capienza_richiesta;

    protected OccupazioneTracciato() {

    }

    public OccupazioneTracciato(Long tracciato_id, TipoOccupazione tipo_occupazione, LocalDateTime dataInizio, LocalDateTime dataFine, int capienza) {
        this.tracciato_id = tracciato_id;
        this.tipo_occupazione = tipo_occupazione;
        this.data_ora_inizio = dataInizio;
        this.data_ora_fine = dataFine;
        this.capienza_richiesta = capienza;
    }

    public Long getOccupazioneId() {
        return occupazione_id;
    }

    public Long getTracciatoId() {
        return tracciato_id;
    }

    public TipoOccupazione getTipoOccupazione() {
        return tipo_occupazione;
    }

    public LocalDateTime getDataOraInizio() {
        return data_ora_inizio;
    }

    public LocalDateTime getDataOraFine() {
        return data_ora_fine;
    }

    public int getCapienzaRichiesta() {
        return capienza_richiesta;
    }
}
