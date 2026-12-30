package it.univaq.kartplay.race;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import it.univaq.kartplay.race.client.BookingServiceClient;
import it.univaq.kartplay.race.client.GaraBooking;
import it.univaq.kartplay.race.exception.RisultatoException;
import it.univaq.kartplay.race.repository.RisultatoRepository;
import it.univaq.kartplay.race.service.RisultatoService;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.support.SimpleTransactionStatus;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionTemplate;

/** Test unitari delle regole di registrazione dei tempi di gara in {@link RisultatoService}. */
class RisultatoServiceTests {

    private final BookingServiceClient booking = mock(BookingServiceClient.class);
    private final RisultatoRepository repository = mock(RisultatoRepository.class);
    private final TransactionTemplate transazioni = new TransactionTemplate() {
        @Override
        public <T> T execute(TransactionCallback<T> azione) {
            return azione.doInTransaction(new SimpleTransactionStatus());
        }
    };
    private final RisultatoService servizio = new RisultatoService(booking, repository, transazioni);

    private GaraBooking gara(long garaId, long fineTraSecondi) {
        Instant fine = Instant.now().plusSeconds(fineTraSecondi);
        return new GaraBooking(garaId, "Coppa Estiva", 1L, "Circuito Nord", true,
                fine.minusSeconds(1800), fine, 10);
    }

    /** Verifica il primo inserimento di un tempo valido su una gara conclusa. */
    @Test
    void registraPrimoTempo() {
        when(booking.gare(null, null, null)).thenReturn(List.of(gara(1L, -600)));
        when(repository.bloccaGaraRiferimento(1L)).thenReturn(true);
        when(repository.risultatiPubblicati(1L)).thenReturn(false);
        when(repository.trovaStatoIscrizione(1L, 10L)).thenReturn(Optional.of("CONFERMATA"));
        when(repository.esisteRisultato(10L)).thenReturn(false);

        boolean creato = servizio.registraTempo(1L, 10L, 75432L);

        assertTrue(creato);
        verify(repository).inserisciRisultato(10L, 75432L);
        verify(repository, never()).aggiornaRisultato(10L, 75432L);
    }

    /** Verifica la correzione di un tempo già registrato prima della pubblicazione. */
    @Test
    void correggeTempoEsistente() {
        when(booking.gare(null, null, null)).thenReturn(List.of(gara(1L, -600)));
        when(repository.bloccaGaraRiferimento(1L)).thenReturn(true);
        when(repository.risultatiPubblicati(1L)).thenReturn(false);
        when(repository.trovaStatoIscrizione(1L, 10L)).thenReturn(Optional.of("CONFERMATA"));
        when(repository.esisteRisultato(10L)).thenReturn(true);

        boolean creato = servizio.registraTempo(1L, 10L, 74100L);

        assertFalse(creato);
        verify(repository).aggiornaRisultato(10L, 74100L);
        verify(repository, never()).inserisciRisultato(10L, 74100L);
    }

    /** Verifica il rifiuto di tempi nulli, zero, negativi o superiori al limite INT UNSIGNED. */
    @Test
    void rifiutaTempoNonValido() {
        assertThrows(IllegalArgumentException.class, () -> servizio.registraTempo(1L, 10L, null));
        assertThrows(IllegalArgumentException.class, () -> servizio.registraTempo(1L, 10L, 0L));
        assertThrows(IllegalArgumentException.class, () -> servizio.registraTempo(1L, 10L, -100L));
        assertThrows(IllegalArgumentException.class, () -> servizio.registraTempo(1L, 10L, 4_294_967_296L));
    }

    /** Verifica che non sia possibile registrare tempi prima della fine della gara. */
    @Test
    void rifiutaGaraNonTerminata() {
        when(booking.gare(null, null, null)).thenReturn(List.of(gara(1L, 600)));

        RisultatoException errore = assertThrows(
                RisultatoException.class, () -> servizio.registraTempo(1L, 10L, 75000L));

        assertEquals(HttpStatus.CONFLICT, errore.getStato());
        assertEquals("GARA_NON_TERMINATA", errore.getCodice());
    }

    /** Verifica il rifiuto se l'iscrizione è annullata. */
    @Test
    void rifiutaIscrizioneNonConfermata() {
        when(booking.gare(null, null, null)).thenReturn(List.of(gara(1L, -600)));
        when(repository.bloccaGaraRiferimento(1L)).thenReturn(true);
        when(repository.risultatiPubblicati(1L)).thenReturn(false);
        when(repository.trovaStatoIscrizione(1L, 10L)).thenReturn(Optional.of("ANNULLATA"));

        RisultatoException errore = assertThrows(
                RisultatoException.class, () -> servizio.registraTempo(1L, 10L, 75000L));

        assertEquals(HttpStatus.CONFLICT, errore.getStato());
        assertEquals("ISCRIZIONE_NON_CONFERMATA", errore.getCodice());
    }

    /** Verifica il rifiuto 404 se l'iscrizione non appartiene alla gara indicata. */
    @Test
    void rifiutaIscrizioneDiAltraGara() {
        when(booking.gare(null, null, null)).thenReturn(List.of(gara(1L, -600)));
        when(repository.bloccaGaraRiferimento(1L)).thenReturn(true);
        when(repository.risultatiPubblicati(1L)).thenReturn(false);
        when(repository.trovaStatoIscrizione(1L, 99L)).thenReturn(Optional.empty());

        RisultatoException errore = assertThrows(
                RisultatoException.class, () -> servizio.registraTempo(1L, 99L, 75000L));

        assertEquals(HttpStatus.NOT_FOUND, errore.getStato());
        assertEquals("RISORSA_NON_TROVATA", errore.getCodice());
    }

    /** Verifica l'immutabilità dei tempi dopo la pubblicazione dei risultati. */
    @Test
    void rifiutaRisultatiPubblicati() {
        when(booking.gare(null, null, null)).thenReturn(List.of(gara(1L, -600)));
        when(repository.bloccaGaraRiferimento(1L)).thenReturn(true);
        when(repository.risultatiPubblicati(1L)).thenReturn(true);

        RisultatoException errore = assertThrows(
                RisultatoException.class, () -> servizio.registraTempo(1L, 10L, 75000L));

        assertEquals(HttpStatus.CONFLICT, errore.getStato());
        assertEquals("RISULTATI_GIA_PUBBLICATI", errore.getCodice());
    }
}
