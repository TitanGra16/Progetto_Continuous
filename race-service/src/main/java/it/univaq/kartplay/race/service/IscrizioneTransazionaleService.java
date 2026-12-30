package it.univaq.kartplay.race.service;

import it.univaq.kartplay.race.client.GaraBooking;
import it.univaq.kartplay.race.exception.IscrizioneRifiutataException;
import it.univaq.kartplay.race.repository.IscrizioneRepository;
import it.univaq.kartplay.race.repository.IscrizioneRepository.IscrizioneEsistente;
import it.univaq.kartplay.race.repository.IscrizioneRepository.StatoIscrizione;
import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class IscrizioneTransazionaleService {
    public record Esito(long iscrizioneId, boolean nuova) {}

    private final IscrizioneRepository iscrizioni;

    public IscrizioneTransazionaleService(IscrizioneRepository iscrizioni) {
        this.iscrizioni = iscrizioni;
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Esito iscrivi(GaraBooking gara, long utenteId) {
        iscrizioni.creaRiferimentoSeManca(gara.garaId());
        iscrizioni.bloccaRiferimento(gara.garaId());

        if (!gara.dataOraInizio().isAfter(Instant.now())) {
            throw new IscrizioneRifiutataException(
                    "ATTIVITA_GIA_INIZIATA", "La gara è già iniziata e non può più ricevere iscrizioni.");
        }

        IscrizioneEsistente esistente = iscrizioni.trovaPerGaraEUtente(gara.garaId(), utenteId).orElse(null);
        if (esistente != null && esistente.stato() == StatoIscrizione.CONFERMATA) {
            throw new IscrizioneRifiutataException(
                    "ISCRIZIONE_ATTIVA_ESISTENTE", "Sei già iscritto a questa gara.");
        }

        if (iscrizioni.contaIscrizioniConfermate(gara.garaId()) >= gara.capienzaMassima()) {
            throw new IscrizioneRifiutataException("POSTI_ESAURITI", "Non ci sono posti disponibili.");
        }

        if (esistente != null) {
            iscrizioni.riattivaIscrizioneAnnullata(esistente.iscrizioneId());
            return new Esito(esistente.iscrizioneId(), false);
        }

        return new Esito(iscrizioni.creaIscrizione(gara.garaId(), utenteId), true);
    }
}
