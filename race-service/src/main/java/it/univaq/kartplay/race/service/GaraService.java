package it.univaq.kartplay.race.service;

import it.univaq.kartplay.race.client.BookingServiceClient;
import it.univaq.kartplay.race.client.GaraBooking;
import it.univaq.kartplay.race.dto.GaraResponse;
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

    public GaraService(BookingServiceClient booking, IscrizioneRepository iscrizioni) {
        this.booking = booking;
        this.iscrizioni = iscrizioni;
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
