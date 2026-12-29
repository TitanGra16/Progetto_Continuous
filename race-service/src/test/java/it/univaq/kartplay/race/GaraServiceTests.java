package it.univaq.kartplay.race;

import static it.univaq.kartplay.race.service.GaraService.Periodo.FUTURA;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import it.univaq.kartplay.race.client.BookingServiceClient;
import it.univaq.kartplay.race.client.GaraBooking;
import it.univaq.kartplay.race.repository.IscrizioneRepository;
import it.univaq.kartplay.race.repository.IscrizioneRepository.Riepilogo;
import it.univaq.kartplay.race.service.GaraService;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class GaraServiceTests {
    private final BookingServiceClient booking = mock(BookingServiceClient.class);
    private final IscrizioneRepository iscrizioni = mock(IscrizioneRepository.class);
    private final GaraService servizio = new GaraService(booking, iscrizioni);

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
}
