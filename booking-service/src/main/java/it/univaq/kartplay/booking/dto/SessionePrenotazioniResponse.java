package it.univaq.kartplay.booking.dto;

import it.univaq.kartplay.booking.datamodel.Prenotazione.Stato;
import java.util.List;

/**
 * Riepilogo delle prenotazioni di una sessione per il monitoraggio del gestore (UE-11).
 *
 * @param sessioneId identificativo della sessione
 * @param capienza capienza totale della sessione
 * @param postiOccupati numero di prenotazioni confermate
 * @param postiDisponibili posti ancora liberi
 * @param prenotazioni elenco delle prenotazioni associate alla sessione
 */
public record SessionePrenotazioniResponse(
        Long sessioneId,
        int capienza,
        long postiOccupati,
        long postiDisponibili,
        List<PrenotazioneCliente> prenotazioni) {

    /**
     * Dati di una singola prenotazione visibili al gestore.
     *
     * @param prenotazioneId identificativo della prenotazione
     * @param utenteId identificativo del cliente
     * @param nome nome pubblico del cliente
     * @param cognome cognome pubblico del cliente
     * @param stato stato della prenotazione ({@code CONFERMATA} o {@code ANNULLATA})
     */
    public record PrenotazioneCliente(
            Long prenotazioneId,
            Long utenteId,
            String nome,
            String cognome,
            Stato stato) {
    }
}
