package it.univaq.kartplay.race.service;

import it.univaq.kartplay.race.client.BookingServiceClient;
import it.univaq.kartplay.race.client.GaraBooking;
import it.univaq.kartplay.race.exception.RisultatoException;
import it.univaq.kartplay.race.repository.RisultatoRepository;
import java.time.Instant;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/** Gestisce l'inserimento e la correzione dei tempi migliori delle gare concluse (UE-17). */
@Service
public class RisultatoService {

    /** Valore massimo rappresentabile nella colonna MySQL {@code INT UNSIGNED}. */
    private static final long MAX_TEMPO_MS = 4_294_967_295L;

    private final BookingServiceClient bookingServiceClient;
    private final RisultatoRepository risultatoRepository;
    private final TransactionTemplate transazioni;

    public RisultatoService(
            BookingServiceClient bookingServiceClient,
            RisultatoRepository risultatoRepository,
            TransactionTemplate transazioni) {
        this.bookingServiceClient = bookingServiceClient;
        this.risultatoRepository = risultatoRepository;
        this.transazioni = transazioni;
    }

    /**
     * Registra o aggiorna il miglior tempo di un partecipante per una gara terminata.
     *
     * <p>La chiamata al Booking Service avviene fuori transazione; la transazione locale
     * viene aperta solo per bloccare {@code gara_riferimento} e scrivere su {@code risultato}.
     *
     * @param garaId identificativo della gara
     * @param iscrizioneId identificativo dell'iscrizione
     * @param tempoMiglioreMs tempo migliore in millisecondi
     * @return {@code true} se il risultato è stato creato, {@code false} se è stato aggiornato
     */
    public boolean registraTempo(long garaId, long iscrizioneId, Long tempoMiglioreMs) {
        validaParametri(garaId, iscrizioneId, tempoMiglioreMs);

        GaraBooking gara = trovaGara(garaId);
        if (gara.dataOraFine().isAfter(Instant.now())) {
            throw new RisultatoException(
                    HttpStatus.CONFLICT,
                    "GARA_NON_TERMINATA",
                    "I risultati possono essere inseriti solo dopo la fine della gara.");
        }

        Boolean creato = transazioni.execute(
                stato -> salvaTempoInTransazione(garaId, iscrizioneId, tempoMiglioreMs));
        return Boolean.TRUE.equals(creato);
    }

    private void validaParametri(long garaId, long iscrizioneId, Long tempoMiglioreMs) {
        if (garaId <= 0 || iscrizioneId <= 0) {
            throw new IllegalArgumentException("Identificativo della gara o dell'iscrizione non valido.");
        }
        if (tempoMiglioreMs == null || tempoMiglioreMs <= 0 || tempoMiglioreMs > MAX_TEMPO_MS) {
            throw new IllegalArgumentException("Il tempo migliore deve essere un intero positivo valido.");
        }
    }

    private GaraBooking trovaGara(long garaId) {
        for (GaraBooking gara : bookingServiceClient.gare(null, null, null)) {
            if (gara.garaId() == garaId) {
                return gara;
            }
        }
        throw new RisultatoException(HttpStatus.NOT_FOUND, "GARA_NON_TROVATA", "Gara non trovata.");
    }

    private boolean salvaTempoInTransazione(long garaId, long iscrizioneId, long tempoMiglioreMs) {
        if (!risultatoRepository.bloccaGaraRiferimento(garaId)) {
            throw new RisultatoException(
                    HttpStatus.NOT_FOUND,
                    "RISORSA_NON_TROVATA",
                    "Iscrizione non trovata per questa gara.");
        }
        if (risultatoRepository.risultatiPubblicati(garaId)) {
            throw new RisultatoException(
                    HttpStatus.CONFLICT,
                    "RISULTATI_GIA_PUBBLICATI",
                    "I risultati della gara sono già stati pubblicati.");
        }

        String statoIscrizione = risultatoRepository.trovaStatoIscrizione(garaId, iscrizioneId)
                .orElseThrow(() -> new RisultatoException(
                        HttpStatus.NOT_FOUND,
                        "RISORSA_NON_TROVATA",
                        "Iscrizione non trovata per questa gara."));

        if (!"CONFERMATA".equals(statoIscrizione)) {
            throw new RisultatoException(
                    HttpStatus.CONFLICT,
                    "ISCRIZIONE_NON_CONFERMATA",
                    "È possibile registrare il tempo solo per un'iscrizione confermata.");
        }

        if (risultatoRepository.esisteRisultato(iscrizioneId)) {
            risultatoRepository.aggiornaRisultato(iscrizioneId, tempoMiglioreMs);
            return false;
        }
        risultatoRepository.inserisciRisultato(iscrizioneId, tempoMiglioreMs);
        return true;
    }
}
