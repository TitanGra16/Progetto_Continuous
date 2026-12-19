package it.univaq.kartplay.user.dto;

public record RegistrazioneResponse(
    Long utenteId,
    String nome,
    String cognome,
    String email,
    String ruolo
) {}