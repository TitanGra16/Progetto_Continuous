package it.univaq.kartplay.booking.repository;

import it.univaq.kartplay.booking.datamodel.Sessione;
import org.springframework.data.jpa.repository.JpaRepository;

/** Accesso alle sessioni salvate in {@code booking_db}. */
public interface SessioneRepository extends JpaRepository<Sessione, Long> {
}