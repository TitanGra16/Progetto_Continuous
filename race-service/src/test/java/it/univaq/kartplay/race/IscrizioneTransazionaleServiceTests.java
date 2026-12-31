package it.univaq.kartplay.race;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import it.univaq.kartplay.race.client.GaraBooking;
import it.univaq.kartplay.race.exception.IscrizioneRifiutataException;
import it.univaq.kartplay.race.repository.IscrizioneRepository;
import it.univaq.kartplay.race.repository.IscrizioneRepository.IscrizioneEsistente;
import it.univaq.kartplay.race.repository.IscrizioneRepository.StatoIscrizione;
import it.univaq.kartplay.race.service.IscrizioneTransazionaleService;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

class IscrizioneTransazionaleServiceTests {
    private final IscrizioneRepository iscrizioni = mock(IscrizioneRepository.class);
    private final IscrizioneTransazionaleService servizio = new IscrizioneTransazionaleService(iscrizioni);

    private GaraBooking gara(int capienza, long traOre) {
        Instant inizio = Instant.now().plusSeconds(traOre * 3600);
        return new GaraBooking(11, "Coppa Junior", 2, "Pista Junior", true,
                inizio, inizio.plusSeconds(1800), capienza);
    }

    @Test
    void creaIscrizioneDopoLockEVerificaCapienza() {
        GaraBooking gara = gara(8, 2);
        when(iscrizioni.trovaPerGaraEUtente(11, 42)).thenReturn(Optional.empty());
        when(iscrizioni.contaIscrizioniConfermate(11)).thenReturn(7L);
        when(iscrizioni.creaIscrizione(11, 42)).thenReturn(31L);

        var esito = servizio.iscrivi(gara, 42);

        assertEquals(new IscrizioneTransazionaleService.Esito(31, true), esito);
        InOrder ordine = inOrder(iscrizioni);
        ordine.verify(iscrizioni).creaRiferimentoSeManca(11);
        ordine.verify(iscrizioni).bloccaRiferimento(11);
        ordine.verify(iscrizioni).trovaPerGaraEUtente(11, 42);
        ordine.verify(iscrizioni).contaIscrizioniConfermate(11);
        ordine.verify(iscrizioni).creaIscrizione(11, 42);
    }

    @Test
    void riattivaLaStessaIscrizioneAnnullata() {
        GaraBooking gara = gara(8, 2);
        when(iscrizioni.trovaPerGaraEUtente(11, 42)).thenReturn(
                Optional.of(new IscrizioneEsistente(31, StatoIscrizione.ANNULLATA)));
        when(iscrizioni.contaIscrizioniConfermate(11)).thenReturn(7L);

        var esito = servizio.iscrivi(gara, 42);

        assertEquals(new IscrizioneTransazionaleService.Esito(31, false), esito);
        verify(iscrizioni).riattivaIscrizioneAnnullata(31);
    }

    @Test
    void rifiutaUnIscrizioneAttivaGiaEsistente() {
        when(iscrizioni.trovaPerGaraEUtente(11, 42)).thenReturn(
                Optional.of(new IscrizioneEsistente(31, StatoIscrizione.CONFERMATA)));

        var errore = assertThrows(IscrizioneRifiutataException.class,
                () -> servizio.iscrivi(gara(8, 2), 42));

        assertEquals("ISCRIZIONE_ATTIVA_ESISTENTE", errore.getCodice());
    }

    @Test
    void rifiutaUnaGaraPienaSenzaScrivere() {
        when(iscrizioni.trovaPerGaraEUtente(11, 42)).thenReturn(Optional.empty());
        when(iscrizioni.contaIscrizioniConfermate(11)).thenReturn(8L);

        var errore = assertThrows(IscrizioneRifiutataException.class,
                () -> servizio.iscrivi(gara(8, 2), 42));

        assertEquals("POSTI_ESAURITI", errore.getCodice());
    }
}
