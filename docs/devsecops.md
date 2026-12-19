# DevSecOps: cosa vogliamo tenere presente

Il professore chiede soprattutto una spiegazione **concettuale** di operations e sicurezza: non dobbiamo simulare strumenti che non abbiamo usato.

## Operations

- Verificare che build e test su GitHub Actions siano verdi.
- Guardare i log del programma e dei container quando qualcosa non parte.
- Avere una procedura semplice e scritta per avviare l'app su un altro computer.
- Aggiungere controlli di funzionamento come `/health` quando hanno senso.

## Sicurezza

- Non pubblicare password, token o file `.env` con credenziali reali.
- Se serviranno segreti in CI, usare i segreti configurati nelle impostazioni GitHub (non nel codice).
- Dare ai compagni solo i permessi di cui hanno bisogno.
- Preferire dipendenze note e tenere controllata la loro versione.
- Non copiare nei log dati sensibili.

## Cosa facciamo adesso e cosa no

**Adesso:** `.gitignore`, permessi minimi della pipeline e nessuna credenziale nel repository. Nei container: utenti non root, solo l'endpoint di health di Actuator esposto (senza dettagli), CORS limitato all'origine esatta del frontend e Nginx con intestazioni di sicurezza (tra cui `Content-Security-Policy`). **Da decidere dopo la traccia:** scansione dipendenze, autenticazione, logging più dettagliato e deploy in rete.
