package it.univaq.kartplay.race.dto;

import java.util.List;

public record PartecipantiResponse(long garaId, int capienza, int numeroIscritti,
        int postiDisponibili, List<Partecipante> partecipanti) {
    public record Partecipante(long iscrizioneId, String nome, String cognome, Long tempoMiglioreMs) {}
}
