package it.univaq.kartplay.race;

import static it.univaq.kartplay.race.service.GaraService.Periodo.FUTURA;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import it.univaq.kartplay.race.client.BookingServiceClient;
import it.univaq.kartplay.race.client.GaraBooking;
import it.univaq.kartplay.race.exception.GaraNonTrovataException;
import it.univaq.kartplay.race.exception.IscrizioneRifiutataException;
import it.univaq.kartplay.race.repository.IscrizioneRepository;
import it.univaq.kartplay.race.repository.IscrizioneRepository.Riepilogo;
import it.univaq.kartplay.race.service.GaraService;
import it.univaq.kartplay.race.service.IscrizioneTransazionaleService;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class GaraServiceTests {
    private final BookingServiceClient booking = mock(BookingServiceClient.class);
    private final IscrizioneRepository iscrizioni = mock(IscrizioneRepository.class);
    private final IscrizioneTransazionaleService iscrizioneTransazionale =
            mock(IscrizioneTransazionaleService.class);
    private final GaraService servizio = new GaraService(booking, iscrizioni, iscrizioneTransazionale);

    private GaraBooking gara(long id, long traOre) {
        Instant inizio = Instant.now().plusSeconds(traOre * 3600);
        return new GaraBooking(id, "Coppa Junior", 1, "Pista Junior", true,
                inizio, inizio.plusSeconds(1800), 8);
    }

    @Test
    void mostraLeGareFutureAncheSeEsaurite() {
        when(booking.gare(null, null, null)).thenReturn(List.of(gara(2, 4), gara(1, 2)));
        when(iscrizioni.riepiloghi(List.of(1L, 2L))).thenReturn(Map.of(
                1L, new Riepilogo(3, false),
                2L, new Riepilogo(8, false)));

        var elenco = servizio.elenco(FUTURA, null, null, null);

        assertEquals(2, elenco.size());
        assertEquals(1L, elenco.getFirst().garaId());
        assertEquals(5, elenco.getFirst().postiDisponibili());
        assertEquals(2L, elenco.getLast().garaId());
        assertEquals(0, elenco.getLast().postiDisponibili());
    }

    @Test
    void elencoVuotoSeLeGareSonoTerminate() {
        when(booking.gare(null, null, null)).thenReturn(List.of(gara(1, -2)));

        assertTrue(servizio.elenco(FUTURA, null, null, null).isEmpty());
    }

    @Test
    void iscriveSoloSeGaraEsistenteFuturaETracciatoAttivo() {
        GaraBooking disponibile = gara(7, 2);
        var esito = new IscrizioneTransazionaleService.Esito(21, true);
        when(booking.gare(null, null, null)).thenReturn(List.of(disponibile));
        when(iscrizioneTransazionale.iscrivi(disponibile, 42L)).thenReturn(esito);

        assertEquals(esito, servizio.iscrivi(7, 42));
    }

    @Test
    void rifiutaUnaGaraAssenteDalProgrammaBooking() {
        when(booking.gare(null, null, null)).thenReturn(List.of());

        assertThrows(GaraNonTrovataException.class, () -> servizio.iscrivi(7, 42));
        verifyNoInteractions(iscrizioneTransazionale);
    }

    @Test
    void rifiutaUnaGaraConTracciatoDisattivato() {
        GaraBooking disattiva = new GaraBooking(7, "Coppa Junior", 1, "Pista Junior", false,
                Instant.now().plusSeconds(3600), Instant.now().plusSeconds(5400), 8);
        when(booking.gare(null, null, null)).thenReturn(List.of(disattiva));

        var errore = assertThrows(IscrizioneRifiutataException.class, () -> servizio.iscrivi(7, 42));

        assertEquals("TRACCIATO_NON_ATTIVO", errore.getCodice());
        verifyNoInteractions(iscrizioneTransazionale);
    }

    @Test
    void rifiutaUnaGaraGiaIniziata() {
        GaraBooking iniziata = gara(7, -1);
        when(booking.gare(null, null, null)).thenReturn(List.of(iniziata));

        var errore = assertThrows(IscrizioneRifiutataException.class, () -> servizio.iscrivi(7, 42));

        assertEquals("ATTIVITA_GIA_INIZIATA", errore.getCodice());
        verifyNoInteractions(iscrizioneTransazionale);
    }
}
