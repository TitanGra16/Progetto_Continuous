package it.univaq.kartplay.race.dto;

import java.util.List;

/**
 * Rappresenta la classifica di una gara.
 *
 * @param garaId identificativo della gara
 * @param risultatiPubblicati indica se tempi e posizioni sono visibili
 * @param partecipanti partecipanti inclusi nella classifica
 */
public record ClassificaResponse(
        long garaId,
        boolean risultatiPubblicati,
        List<Partecipante> partecipanti
    ) {
    /**
     * Rappresenta un partecipante della classifica.
     *
     * @param nome nome del partecipante
     * @param cognome cognome del partecipante
     * @param posizione posizione in classifica, null se non pubblicata
     * @param tempoMiglioreMs miglior tempo in millisecondi, null se non pubblicato
     */
    public record Partecipante(
            String nome,
            String cognome,
            Long posizione,
            Long tempoMiglioreMs) {
    }
}
