package it.univaq.continuous;

/** Un messaggio molto semplice su cui provare i primi unit test. */
public class MessageService {

    private MessageService() {
        // Classe di utilità: non ci serve creare oggetti.
    }

    public static String welcome() {
        return "Ciao dal progetto CI/CD!";
    }
}
