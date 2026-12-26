package it.univaq.kartplay.booking.validation;

import it.univaq.kartplay.booking.dto.TracciatoRequest;

/** Controlla i dati di un tracciato e toglie gli spazi esterni dai testi. */
public class TracciatoValidator {

    private static final int NOME_MASSIMO = 150;
    private static final int DESCRIZIONE_MASSIMA = 1000;

    private TracciatoValidator() {
    }

    /**
     * Valida un nuovo tracciato: tutti i campi sono obbligatori.
     *
     * @throws IllegalArgumentException se un campo manca o non è valido
     */
    public static TracciatoRequest validaCreazione(TracciatoRequest dati) {
        if (dati.nome() == null || dati.descrizione() == null
                || dati.lunghezzaM() == null || dati.capienzaMassima() == null) {
            throw new IllegalArgumentException("Nome, descrizione, lunghezza e capienza sono obbligatori.");
        }
        return validaCampi(dati);
    }

    /**
     * Valida una modifica: basta un campo, quelli assenti restano {@code null}.
     *
     * @throws IllegalArgumentException se non c'è nessun campo o uno non è valido
     */
    public static TracciatoRequest validaModifica(TracciatoRequest dati) {
        if (dati.nome() == null && dati.descrizione() == null
                && dati.lunghezzaM() == null && dati.capienzaMassima() == null) {
            throw new IllegalArgumentException("Indica almeno un campo da modificare.");
        }
        return validaCampi(dati);
    }

    private static TracciatoRequest validaCampi(TracciatoRequest dati) {
        return new TracciatoRequest(
                validaTesto(dati.nome(), "Il nome", NOME_MASSIMO),
                validaTesto(dati.descrizione(), "La descrizione", DESCRIZIONE_MASSIMA),
                validaNumero(dati.lunghezzaM(), "La lunghezza"),
                validaNumero(dati.capienzaMassima(), "La capienza")
        );
    }

    private static String validaTesto(String valore, String campo, int massimo) {
        if (valore == null) {
            return null;
        }
        String pulito = valore.strip();
        if (pulito.isEmpty() || pulito.length() > massimo) {
            throw new IllegalArgumentException(campo + " deve avere da 1 a " + massimo + " caratteri.");
        }
        return pulito;
    }

    private static Integer validaNumero(Integer valore, String campo) {
        if (valore != null && valore <= 0) {
            throw new IllegalArgumentException(campo + " deve essere maggiore di zero.");
        }
        return valore;
    }
}
