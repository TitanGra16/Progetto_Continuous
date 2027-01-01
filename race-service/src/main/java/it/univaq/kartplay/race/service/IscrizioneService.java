package it.univaq.kartplay.race.service;

import it.univaq.kartplay.race.client.BookingServiceClient;
import it.univaq.kartplay.race.client.GaraBooking;
import it.univaq.kartplay.race.dto.IscrizioneElencoResponse;
import it.univaq.kartplay.race.exception.ServizioNonDisponibileException;
import it.univaq.kartplay.race.repository.IscrizioneRepository;
import it.univaq.kartplay.race.repository.IscrizioneRepository.IscrizioneCliente;
import it.univaq.kartplay.race.repository.IscrizioneRepository.StatoIscrizione;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

@Service
public class IscrizioneService {
    private final BookingServiceClient booking;
    private final IscrizioneRepository iscrizioni;

    public IscrizioneService(BookingServiceClient booking, IscrizioneRepository iscrizioni) {
        this.booking = booking;
        this.iscrizioni = iscrizioni;
    }

    /**
     * Restituisce le iscrizioni del cliente (UE-17): prima le gare future, dalla più vicina,
     * poi quelle già iniziate o concluse, dalla più recente.
     *
     * @param stato filtro facoltativo
     * @throws ServizioNonDisponibileException se Booking non fornisce i dati di tutte le gare
     */
    public List<IscrizioneElencoResponse> consulta(long utenteId, StatoIscrizione stato) {
        List<IscrizioneCliente> trovate = iscrizioni.trovaPerUtente(utenteId, stato);
        if (trovate.isEmpty()) return List.of();

        Map<Long, GaraBooking> gare = new HashMap<>();
        for (GaraBooking gara : booking.gare(null, null, null)) {
            gare.put(gara.garaId(), gara);
        }

        Instant ora = Instant.now();
        List<IscrizioneElencoResponse> future = new ArrayList<>();
        List<IscrizioneElencoResponse> passate = new ArrayList<>();
        for (IscrizioneCliente iscrizione : trovate) {
            GaraBooking gara = gare.get(iscrizione.garaId());
            // Meglio un errore che un elenco incompleto.
            if (gara == null) throw new ServizioNonDisponibileException();
            var risposta = new IscrizioneElencoResponse(iscrizione.iscrizioneId(), gara.garaId(),
                    gara.nome(), gara.tracciatoId(), gara.nomeTracciato(),
                    gara.dataOraInizio(), gara.dataOraFine(), iscrizione.stato());
            if (gara.dataOraInizio().isAfter(ora)) {
                future.add(risposta);
            } else {
                passate.add(risposta);
            }
        }

        var perInizio = Comparator.comparing(IscrizioneElencoResponse::dataOraInizio);
        future.sort(perInizio);
        passate.sort(perInizio.reversed());
        future.addAll(passate);
        return future;
    }
}
