package it.univaq.continuous;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class MessageServiceTest {

    @Test
    void ilMessaggioDiBenvenutoNonEvuoto() {
        assertFalse(MessageService.welcome().isBlank());
    }

    @Test
    void ilMessaggioDiBenvenutoEQuelloAtteso() {
        assertEquals("Ciao dal progetto CI/CD!", MessageService.welcome());
    }
}
