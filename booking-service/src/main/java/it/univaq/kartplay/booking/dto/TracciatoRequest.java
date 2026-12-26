package it.univaq.kartplay.booking.dto;

/**
 * Dati inviati dal gestore per creare o modificare un tracciato (UE-03).
 * Nella modifica i campi assenti restano invariati.
 *
 * @param nome nome del tracciato
 * @param descrizione descrizione mostrata nel catalogo
 * @param lunghezzaM lunghezza in metri
 * @param capienzaMassima numero massimo di piloti
 */
public record TracciatoRequest(
    String nome,
    String descrizione,
    Integer lunghezzaM,
    Integer capienzaMassima
) {}
