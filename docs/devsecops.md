# DevSecOps

Durante lo sviluppo di Kart Play abbiamo cercato di tenere
in considerazione sia il funzionamento dell'applicazione
sia gli aspetti legati alla sicurezza e alla gestione
dell'ambiente di esecuzione.

## Sviluppo

Utilizziamo Git e GitHub per tenere traccia delle modifiche
apportate al progetto.

Ogni funzionalità viene sviluppata su un branch dedicato
e successivamente integrata tramite Pull Request.

Prima del merge controlliamo il codice e verifichiamo
che la pipeline venga completata correttamente.

## Sicurezza

### Gestione delle password

Le password degli utenti vengono salvate nel database
utilizzando BCrypt.

Durante il login viene verificata la corrispondenza
tra la password inserita e l'hash salvato.

### Controllo degli accessi

L'applicazione distingue due ruoli:

- CLIENTE
- GESTORE

La registrazione assegna automaticamente il ruolo CLIENTE.

Le operazioni riservate al gestore vengono controllate
anche dal backend, in modo che un cliente non possa
eseguirle semplicemente modificando una richiesta.

### Configurazione

Le credenziali utilizzate per configurare i servizi
vengono gestite tramite variabili di ambiente.

Il file .env non viene caricato nella repository.
È presente invece un file .env.example che contiene
i valori di esempio necessari per configurare il progetto.

### Database

Ogni microservizio utilizza un proprio database
e un proprio account MySQL.

Questo permette di separare i dati dei servizi
e di limitare gli accessi ai rispettivi database.

### Frontend e container

Per il frontend abbiamo configurato CORS e alcune
intestazioni di sicurezza tramite Nginx.

I container applicativi utilizzano utenti non root.

La pipeline GitHub Actions ha permessi di lettura
sul contenuto della repository.

## Gestione dell'applicazione

Per avviare l'applicazione utilizziamo Docker Compose,
in modo da avere una configurazione comune per tutti
i componenti del gruppo.

Per verificare lo stato dei servizi utilizziamo
Spring Boot Actuator tramite l'endpoint /actuator/health.

Durante l'esecuzione della pipeline vengono controllati:

- Compilazione del progetto.
- Test automatici.
- Costruzione delle immagini Docker.
- Avvio dei container.
- Disponibilità dei servizi e del frontend.
- Registrazione di un cliente di prova.

In caso di errore possiamo consultare i log della pipeline
e dei container per individuare il problema.

## Possibili miglioramenti

In futuro si potrebbero aggiungere controlli automatici
sulle vulnerabilità delle dipendenze e strumenti per
raccogliere i log dei servizi in un unico punto.
