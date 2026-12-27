package it.univaq.kartplay.booking;

import java.util.TimeZone;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Punto di avvio del microservizio Booking Service di Kart Play. */
@SpringBootApplication
public class BookingServiceApplication {

    static {
        // Uniforma la conversione JDBC di LocalDateTime al fuso UTC usato dal database.
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
    }

    public static void main(String[] args) {
        SpringApplication.run(BookingServiceApplication.class, args);
    }
}
