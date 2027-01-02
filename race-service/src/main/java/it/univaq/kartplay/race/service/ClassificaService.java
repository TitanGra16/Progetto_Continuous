package it.univaq.kartplay.race.service;

import it.univaq.kartplay.race.client.BookingServiceClient;
import it.univaq.kartplay.race.client.GaraBooking;
import it.univaq.kartplay.race.client.UserServiceClient;
import it.univaq.kartplay.race.client.UserServiceClient.NomePubblico;
import it.univaq.kartplay.race.dto.ClassificaResponse;
import it.univaq.kartplay.race.dto.ClassificaResponse.Partecipante;
import it.univaq.kartplay.race.exception.RisultatoException;
import it.univaq.kartplay.race.exception.ServizioNonDisponibileException;
import it.univaq.kartplay.race.repository.RisultatoRepository;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class ClassificaService {
    private final RisultatoRepository risultatoRepository;
    private final BookingServiceClient booking;
    private final UserServiceClient utenti;

    public ClassificaService(
            RisultatoRepository risultatoRepository,
            BookingServiceClient booking,
            UserServiceClient utenti) {
        this.risultatoRepository = risultatoRepository;
        this.booking = booking;
        this.utenti = utenti;
    }

    public ClassificaResponse costruisciClassifica(Long garaId) {
        if (garaId == null || garaId <= 0) {
            throw new IllegalArgumentException("Identificativo della gara non valido.");
        }

        GaraBooking gara = booking.gare(null, null, null).stream()
                .filter(programmata -> programmata.garaId() == garaId)
                .findFirst()
                .orElseThrow(() -> new RisultatoException(
                        HttpStatus.NOT_FOUND, "GARA_NON_TROVATA", "Gara non trovata."));
        if (gara.dataOraFine().isAfter(Instant.now())) {
            throw new RisultatoException(
                    HttpStatus.CONFLICT, "GARA_NON_TERMINATA", "La gara non è ancora terminata.");
        }

        var risultatoPubblicato = risultatoRepository.risultatiPubblicati(garaId);
        var risultati = risultatoRepository.recuperaRisultati(garaId);
        var utentiId = risultati.stream()
                .map(risultato -> ((Number) risultato.get("utente_id")).longValue())
                .toList();
        var nomi = utenti.nomiPubblici(utentiId);

        List<Map<String, Object>> ordinati = new ArrayList<>(risultati);
        if (risultatoPubblicato) {
            ordinati.sort(Comparator.comparing(
                    ClassificaService::tempoMiglioreMs,
                    Comparator.nullsLast(Comparator.naturalOrder())));
        }

        List<Partecipante> partecipanti = new ArrayList<>();
        Long tempoPrecedente = null;
        Long posizionePrecedente = null;
        for (int indice = 0; indice < ordinati.size(); indice++) {
            Map<String, Object> risultato = ordinati.get(indice);
            long utenteId = ((Number) risultato.get("utente_id")).longValue();
            NomePubblico persona = nomi.get(utenteId);
            if (persona == null) {
                throw new ServizioNonDisponibileException();
            }

            Long tempo = risultatoPubblicato ? tempoMiglioreMs(risultato) : null;
            Long posizione = null;
            if (tempo != null) {
                posizione = tempo.equals(tempoPrecedente)
                        ? posizionePrecedente
                        : (long) indice + 1;
                tempoPrecedente = tempo;
                posizionePrecedente = posizione;
            }

            partecipanti.add(new Partecipante(persona.nome(), persona.cognome(), posizione, tempo));
        }

        return new ClassificaResponse(garaId, risultatoPubblicato, partecipanti);
    }

    private static Long tempoMiglioreMs(Map<String, Object> risultato) {
        Object tempo = risultato.get("tempo_migliore_ms");
        return tempo instanceof Number ? ((Number) tempo).longValue() : null;
    }
}
