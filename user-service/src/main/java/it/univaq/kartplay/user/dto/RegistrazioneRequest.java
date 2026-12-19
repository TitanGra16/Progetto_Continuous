package it.univaq.kartplay.user.dto;
public record RegistrazioneRequest(
    String nome,
    String cognome,
    String email,
    String password
) {}
