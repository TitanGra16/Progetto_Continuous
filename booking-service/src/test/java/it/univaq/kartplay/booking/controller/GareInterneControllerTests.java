package it.univaq.kartplay.booking.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

import it.univaq.kartplay.booking.repository.ProgrammaGareRepository;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class GareInterneControllerTests {
    @Test
    void rifiutaCredenzialeAssenteOErrataPrimaDiLeggereLeGare() {
        var programma = mock(ProgrammaGareRepository.class);
        var controller = new GareInterneController(programma, "chiave-test");

        assertEquals(HttpStatus.UNAUTHORIZED, controller.elenco(null, null, null, null).getStatusCode());
        assertEquals(HttpStatus.UNAUTHORIZED, controller.elenco("errata", null, null, null).getStatusCode());
        verifyNoInteractions(programma);
        assertEquals(HttpStatus.OK, controller.elenco("chiave-test", null, null, null).getStatusCode());
    }
}
