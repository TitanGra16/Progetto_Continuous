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
    private Long occupazioneId;

    @Column(nullable = false, name = "tracciato_id")
    private Long tracciatoId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, name = "tipo_occupazione")
    private TipoOccupazione tipoOccupazione;

    public enum TipoOccupazione {
        SESSIONE,
        GARA
    }

    @Column(nullable = false, name = "data_ora_inizio")
    private LocalDateTime dataOraInizio;

    @Column(nullable = false, name = "data_ora_fine")
    private LocalDateTime dataOraFine;

    @Column(nullable = false, name = "capienza_richiesta")
    private int capienzaRichiesta;

    protected OccupazioneTracciato() {

    }

    public OccupazioneTracciato(
            Long tracciatoId,
            TipoOccupazione tipoOccupazione,
            LocalDateTime dataOraInizio,
            LocalDateTime dataOraFine,
            int capienzaRichiesta) {
        this.tracciatoId = tracciatoId;
        this.tipoOccupazione = tipoOccupazione;
        this.dataOraInizio = dataOraInizio;
        this.dataOraFine = dataOraFine;
        this.capienzaRichiesta = capienzaRichiesta;
    }

    public Long getOccupazioneId() {
        return occupazioneId;
    }

    public Long getTracciatoId() {
        return tracciatoId;
    }

    public TipoOccupazione getTipoOccupazione() {
        return tipoOccupazione;
    }

    public LocalDateTime getDataOraInizio() {
        return dataOraInizio;
    }

    public LocalDateTime getDataOraFine() {
        return dataOraFine;
    }

    public int getCapienzaRichiesta() {
        return capienzaRichiesta;
    }
}
