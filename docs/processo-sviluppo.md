# Come abbiamo deciso di lavorare

## Processo scelto: Agile leggero, organizzazione Kanban

Tra un processo sequenziale e uno Agile, **per ora preferiamo Agile** perché la traccia non è ancora definita e vogliamo poter cambiare il lavoro senza riscrivere ogni volta tutto il piano. Quando avremo la consegna potremo confermare o rivedere questa decisione.

Per organizzare le attività vogliamo usare **Kanban**, senza ruoli Scrum imposti artificialmente e senza riunioni solo per formalità. Per un gruppo piccolo ci sembra più semplice: vediamo cosa è da fare, cosa è in corso e cosa è finito.

## Strumenti

- GitHub Issues: attività, bug e user stories.
- GitHub Pull Requests: revisione delle modifiche.
- GitHub Actions: build e test automatici.
- GitHub Projects (da creare se utile): piccola board Kanban.

Le colonne che proponiamo per la board sono **Da fare / In corso / In review / Fatto**. La board non è già stata creata dallo ZIP.

## Ruoli del gruppo

Siamo Giuseppe Maglione, Marco Marinanza, Francesco Patricelli e Davide. Tutti scriviamo codice e ci alterniamo nella documentazione, nei test e nelle review. Quando arriverà la traccia assegneremo referenti per le diverse attività e per la CI, senza impedire agli altri di intervenire.

## Piccole iterazioni

Per iniziare ci diamo obiettivi settimanali semplici, ad esempio 2-3 Issues completabili, e facciamo un breve confronto per verificare:

- che cosa è stato chiuso;
- che cosa è bloccato;
- cosa provare nella settimana successiva.

Come misura di avanzamento possiamo guardare quante Issues previste sono state chiuse e quali test sono passati. Non contiamo le righe di codice: non dicono quanto è buono il risultato.

## Branching

Usiamo **GitHub Flow**: un solo branch stabile `Main`; branch temporanei per ogni attività; Pull Request, review e squash merge. Vedi `CONTRIBUTING.md`.
