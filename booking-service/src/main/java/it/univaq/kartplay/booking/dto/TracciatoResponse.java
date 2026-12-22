package it.univaq.kartplay.booking.dto;

import it.univaq.kartplay.booking.datamodel.Tracciato;

/**
 * Dati di un tracciato restituiti dalle API REST.
 *
 * @param tracciatoId identificativo del tracciato
 * @param nome nome del tracciato
 * @param descrizione descrizione del tracciato
 * @param lunghezzaM lunghezza in metri
 * @param capienzaMassima numero massimo di piloti
 * @param attivo {@code false} se il tracciato è stato disattivato
 */
public record TracciatoResponse(
    Long tracciatoId,
    String nome,
    String descrizione,
    int lunghezzaM,
    int capienzaMassima,
    boolean attivo
) {

    /** Crea la risposta a partire dall'entità letta dal database. */
    public static TracciatoResponse da(Tracciato tracciato) {
        return new TracciatoResponse(
                tracciato.getId(),
                tracciato.getNome(),
                tracciato.getDescrizione(),
                tracciato.getLunghezzaM(),
                tracciato.getCapienzaMassima(),
                tracciato.isAttivo()
        );
    }
}
