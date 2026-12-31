package it.univaq.kartplay.race.service;

import it.univaq.kartplay.race.client.BookingServiceClient;
import it.univaq.kartplay.race.client.UserServiceClient;
import it.univaq.kartplay.race.dto.PartecipantiResponse;
import it.univaq.kartplay.race.dto.PartecipantiResponse.Partecipante;
import it.univaq.kartplay.race.exception.ServizioNonDisponibileException;
import it.univaq.kartplay.race.repository.PartecipanteRepository;
import it.univaq.kartplay.race.repository.PartecipanteRepository.Iscritto;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
public class PartecipantiService {
    private final BookingServiceClient booking;
    private final PartecipanteRepository repository;
    private final UserServiceClient utenti;

    public PartecipantiService(BookingServiceClient booking, PartecipanteRepository repository,
            UserServiceClient utenti) {
        this.booking = booking;
        this.repository = repository;
        this.utenti = utenti;
    }

    public Optional<PartecipantiResponse> elenco(long garaId) {
        return booking.gare(null, null, null).stream()
                .filter(gara -> gara.garaId() == garaId)
                .findFirst()
                .map(gara -> riepilogo(garaId, gara.capienzaMassima()));
    }

    private PartecipantiResponse riepilogo(long garaId, int capienza) {
        var iscritti = repository.confermati(garaId);
        var nomi = utenti.nomiPubblici(iscritti.stream().map(Iscritto::utenteId).toList());
        var partecipanti = iscritti.stream().map(iscritto -> {
            var pilota = nomi.get(iscritto.utenteId());
            if (pilota == null) throw new ServizioNonDisponibileException();
            return new Partecipante(iscritto.iscrizioneId(), pilota.nome(), pilota.cognome(),
                    iscritto.tempoMiglioreMs());
        }).toList();
        return new PartecipantiResponse(garaId, capienza, iscritti.size(),
                Math.max(0, capienza - iscritti.size()), partecipanti);
    }
}
