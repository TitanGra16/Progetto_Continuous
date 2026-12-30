package it.univaq.kartplay.race.service;

import it.univaq.kartplay.race.client.BookingServiceClient;
import it.univaq.kartplay.race.client.GaraBooking;
import it.univaq.kartplay.race.dto.GaraResponse;
import it.univaq.kartplay.race.exception.GaraNonTrovataException;
import it.univaq.kartplay.race.exception.IscrizioneRifiutataException;
import it.univaq.kartplay.race.repository.IscrizioneRepository;
import it.univaq.kartplay.race.repository.IscrizioneRepository.Riepilogo;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

@Service
public class GaraService {
    public enum Periodo { FUTURA, CONCLUSA }

    private final BookingServiceClient booking;
    private final IscrizioneRepository iscrizioni;
    private final IscrizioneTransazionaleService iscrizioneTransazionale;

    public GaraService(BookingServiceClient booking, IscrizioneRepository iscrizioni,
            IscrizioneTransazionaleService iscrizioneTransazionale) {
        this.booking = booking;
        this.iscrizioni = iscrizioni;
        this.iscrizioneTransazionale = iscrizioneTransazionale;
    }

    public IscrizioneTransazionaleService.Esito iscrivi(long garaId, long utenteId) {
        if (garaId <= 0) throw new GaraNonTrovataException(garaId);
        GaraBooking gara = booking.gare(null, null, null).stream()
                .filter(programmata -> programmata.garaId() == garaId)
                .findFirst()
                .orElseThrow(() -> new GaraNonTrovataException(garaId));

        if (!gara.tracciatoAttivo()) {
            throw new IscrizioneRifiutataException(
                    "TRACCIATO_NON_ATTIVO", "Il tracciato è disattivato e la gara non può ricevere iscrizioni.");
        }
        if (!gara.dataOraInizio().isAfter(Instant.now())) {
            throw new IscrizioneRifiutataException(
                    "ATTIVITA_GIA_INIZIATA", "La gara è già iniziata e non può più ricevere iscrizioni.");
        }

        return iscrizioneTransazionale.iscrivi(gara, utenteId);
    }

    public List<GaraResponse> elenco(Periodo periodo, Long tracciatoId, Instant da, Instant a) {
        if ((tracciatoId != null && tracciatoId <= 0) || (da != null && a != null && !da.isBefore(a))) {
            throw new IllegalArgumentException("Filtri non validi");
        }
        List<GaraBooking> programma = booking.gare(tracciatoId, da, a);
        Instant ora = Instant.now();
        List<GaraBooking> gare = programma.stream()
                .filter(gara -> nelPeriodo(gara, periodo, ora))
                .sorted(Comparator.comparing(GaraBooking::dataOraInizio))
                .toList();

        List<Long> id = gare.stream().map(GaraBooking::garaId).toList();
        Map<Long, Riepilogo> riepiloghi = iscrizioni.riepiloghi(id);
        List<GaraResponse> elenco = new ArrayList<>();
        for (GaraBooking gara : gare) {
            // Una gara senza iscrizioni può esistere solo in Booking.
            Riepilogo dati = riepiloghi.getOrDefault(gara.garaId(), new Riepilogo(0, false));
            long liberi = Math.max(0, gara.capienzaMassima() - dati.confermate());
            elenco.add(new GaraResponse(gara.garaId(), gara.nome(), gara.tracciatoId(),
                    gara.nomeTracciato(), gara.dataOraInizio(), gara.dataOraFine(),
                    gara.capienzaMassima(), liberi, dati.risultatiPubblicati()));
        }
        return elenco;
    }

    private boolean nelPeriodo(GaraBooking gara, Periodo periodo, Instant ora) {
        if (periodo == Periodo.FUTURA) {
            return gara.dataOraInizio().isAfter(ora);
        }
        return !gara.dataOraFine().isAfter(ora);
    }
}
