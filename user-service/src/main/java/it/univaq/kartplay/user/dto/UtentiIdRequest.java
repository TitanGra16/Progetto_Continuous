package it.univaq.kartplay.user.dto;

import java.util.*;
/**
 * 
 * UtentiIdRequest
 * @param utentiId
 * @param nome
 * @param cognome
 */
public record UtentiIdRequest(
    List<Long> utentiId,
    String nome,
    String cognome
) {}