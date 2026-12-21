package it.univaq.kartplay.user.datamodel;

/**
 * Ruoli applicativi previsti per gli utenti di Kart Play.
 *
 * <p>Ogni account dispone di un solo ruolo: la registrazione pubblica assegna
 * sempre {@link #CLIENTE}, mentre gli account {@link #GESTORE} sono predisposti
 * dal sistema.
 */
public enum Ruolo {

    /** Utente finale che può prenotare sessioni, iscriversi alle gare e consultare classifiche. */
    CLIENTE,

    /** Amministratore dell'impianto che gestisce tracciati, sessioni, gare e pubblicazione dei risultati. */
    GESTORE
}