package it.univaq.kartplay.booking.repository;

import it.univaq.kartplay.booking.datamodel.Tracciato;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/** Accesso ai tracciati salvati nel database. */
public interface TracciatoRepository extends JpaRepository<Tracciato, Long> {

    /** Restituisce i soli tracciati attivi, ordinati per nome. */
    List<Tracciato> findAllByAttivoTrueOrderByNomeAsc();
}
