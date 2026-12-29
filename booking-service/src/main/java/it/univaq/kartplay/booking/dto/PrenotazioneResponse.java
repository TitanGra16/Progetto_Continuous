package it.univaq.kartplay.booking.dto;

import it.univaq.kartplay.booking.datamodel.Prenotazione;

public record PrenotazioneResponse(
        Long prenotazioneId,
        Long sessioneId,
        Prenotazione.Stato stato) {

    public static PrenotazioneResponse da(Prenotazione prenotazione) {
        return new PrenotazioneResponse(
                prenotazione.getId(), prenotazione.getSessioneId(), prenotazione.getStato());
    }
}
