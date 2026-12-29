package it.univaq.kartplay.booking.repository;

import it.univaq.kartplay.booking.datamodel.Gara;
import org.springframework.data.jpa.repository.JpaRepository;

/** Accesso alle gare salvate in {@code booking_db}. */
public interface GaraRepository extends JpaRepository<Gara, Long> {
}
