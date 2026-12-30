# Scelte tecnologiche

Per realizzare Kart Play abbiamo scelto strumenti che ci
permettessero di sviluppare, testare e avviare il progetto
su computer diversi.

## Tecnologie utilizzate

| Tecnologia | Utilizzo |
| --- | --- |
| Java 21 | Sviluppo del backend |
| Spring Boot | Realizzazione dei tre microservizi |
| Spring Security | Autenticazione e controllo degli accessi |
| MySQL | Memorizzazione dei dati |
| Flyway | Gestione delle migrazioni del database |
| HTML, CSS e JavaScript | Realizzazione del frontend |
| Nginx | Distribuzione dei file statici |
| Maven | Compilazione e gestione delle dipendenze |
| JUnit | Test automatici |
| Testcontainers | Test di integrazione con MySQL |
| Docker | Creazione delle immagini |
| Docker Compose | Avvio dell'applicazione |
| GitHub Actions | Esecuzione della pipeline CI |
| GitHub Projects | Organizzazione delle attività |
| Excel | Product Backlog e pianificazione |

## Motivazioni

Abbiamo scelto Spring Boot per realizzare i microservizi
e Maven per gestire le dipendenze e la compilazione dei
diversi moduli.

Per il frontend abbiamo utilizzato HTML, CSS e JavaScript,
dato che le funzionalità previste potevano essere realizzate
senza aggiungere altri framework.

Docker Compose ci permette di avviare l'applicazione
utilizzando una configurazione comune.

Per la gestione del codice e delle attività abbiamo
utilizzato GitHub, sfruttando anche GitHub Actions per
eseguire automaticamente i test.

## Approfondimenti

- [Architettura e confronto tra tecnologie](architecture.md)
- [Continuous Integration](ci-cd.md)
- [Processo di sviluppo](processo-sviluppo.md)
- [DevSecOps](devsecops.md)
