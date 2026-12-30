# Debito tecnico

Durante lo sviluppo abbiamo incontrato alcuni problemi
che, pur non impedendo sempre il funzionamento
dell'applicazione, rendevano più complicato modificare
il codice o verificare le funzionalità.

Abbiamo quindi deciso di dedicare alcune attività
alla loro risoluzione.

## Problemi individuati

| Problema | Priorità | Stato | Riferimento |
| --- | --- | --- | --- |
| Test ridondanti | Media | Risolto | [#36](https://github.com/TitanGra16/Progetto_Continuous/issues/36) |
| Tempi elevati della CI | Media | Da monitorare | [#38](https://github.com/TitanGra16/Progetto_Continuous/issues/38) |
| Test instabile sul formato delle date | Alta | Risolto | [#69](https://github.com/TitanGra16/Progetto_Continuous/issues/69) |
| Documentazione non aggiornata | Media | In corso | [#67](https://github.com/TitanGra16/Progetto_Continuous/issues/67) |

## Riduzione dei test ridondanti

Durante la prima settimana abbiamo scritto diversi test
per verificare il funzionamento dei microservizi.

Con l'avanzamento del progetto ci siamo accorti che alcuni
controlli venivano ripetuti più volte e che la suite
stava diventando difficile da mantenere.

Abbiamo quindi rivisto i test dei tre microservizi,
eliminando quelli ridondanti e mantenendo i controlli
sui comportamenti principali.

L'intervento è stato effettuato nella PR #37.

## Tempi di esecuzione della CI

Durante le prove in locale abbiamo notato che la build
richiedeva parecchio tempo.

Abbiamo quindi introdotto l'esecuzione parallela dei moduli
Maven tramite l'opzione `-T 3` e rivisto alcune configurazioni
dei test.

Confrontando due esecuzioni su GitHub Actions abbiamo
ottenuto i seguenti risultati.

| Esecuzione | Tempo Maven |
| --- | --- |
| Prima della modifica | 1 minuto e 25 secondi |
| Dopo la modifica | 1 minuto e 31 secondi |

In queste due esecuzioni non abbiamo riscontrato un
miglioramento dei tempi sulla CI. Dato che i tempi possono
variare tra un'esecuzione e l'altra, abbiamo deciso di
continuare a monitorarli.

- [Pipeline precedente](https://github.com/TitanGra16/Progetto_Continuous/actions/runs/52027396865)
- [Pipeline successiva](https://github.com/TitanGra16/Progetto_Continuous/actions/runs/52029595363)

## Test sul formato delle date

Durante lo Sprint 2 una pipeline è fallita a causa
di un test sul formato delle date.

Quando i secondi erano pari a zero, il valore atteso
poteva essere rappresentato senza i secondi, mentre
la risposta dell'API li conteneva.

Abbiamo corretto il test utilizzando un formato esplicito,
in modo che il confronto fosse sempre coerente.

Il problema è stato risolto nella PR #70.

## Aggiornamento della documentazione

Alcuni documenti erano stati scritti all'inizio del progetto
e descrivevano funzionalità che nel frattempo erano state
implementate o modificate.

Abbiamo quindi previsto un'attività dedicata alla revisione
della documentazione durante lo Sprint 3.

## Come gestiamo eventuali nuovi problemi

Quando individuiamo un problema valutiamo insieme quanto
incide sul progetto e quanto è urgente risolverlo.

Se richiede un intervento specifico, apriamo una Issue
e la inseriamo nel Project, assegnandole una priorità.
