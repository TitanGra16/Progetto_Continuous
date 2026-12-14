# Checklist: 30 criteri del professore

Questa è una versione **riassunta con parole nostre** del PDF "Criteri valutazione progetto CI/CD" ricevuto dal professore. Non sostituisce il documento originale. Aggiorniamola man mano che lavoriamo sul progetto finale.

**Come usarla:** una casella va spuntata solo quando abbiamo **svolto e verificato** l'attività nel progetto definitivo, non perché nello ZIP esiste già qualche file di esempio. Per ogni punto possiamo aggiungere un link alla Issue, alla PR o ai documenti.

## Processo di sviluppo

- [ ] **1. Obiettivo e utenti:** descrivere a chi serve l'app e perché. → `docs/progetto.md`
- [ ] **2. Requisiti:** indicare funzionalità e requisiti non funzionali (es. tempi, sicurezza). → `docs/progetto.md`
- [ ] **3. Scelta SDP:** motivare la scelta Agile rispetto a un processo sequenziale. → `docs/processo-sviluppo.md`
- [ ] **4. Framework:** motivare l'organizzazione Kanban e descriverne il flusso. → GitHub Projects, `docs/processo-sviluppo.md`
- [ ] **5. Team, ruoli e attività:** documentare i componenti, l'organizzazione del lavoro e il confronto nel gruppo senza attribuire ruoli non concordati. → `docs/processo-sviluppo.md`
- [ ] **6. Backlog e storie utente:** Product Backlog Excel con ID, user stories, criteri di accettazione, priorità e stime; GitHub Issues per le attività operative. → Excel + GitHub Issues
- [ ] **7. Pianificazione e avanzamento:** definire obiettivi settimanali e misurare attività pianificate/completate, percentuale di completamento, incomplete o bloccate ed esiti CI. → Excel, GitHub Projects, `docs/processo-sviluppo.md`
- [ ] **8. Debito tecnico:** individuare e gestire problemi di qualità o miglioramento. → GitHub Issues con label `technical-debt`

## Git e collaborazione

- [ ] **9. Branching model:** spiegare la scelta di GitHub Flow. → `CONTRIBUTING.md`
- [ ] **10. Configurazione GitHub:** usare repository, Issues, Project, label e regole di collaborazione; la branch protection non è attiva nella repository privata e le regole del gruppo non sono imposte tecnicamente. → GitHub + `CONTRIBUTING.md`
- [ ] **11. Funzionalità GitHub avanzate:** dimostrare almeno una Pull Request revisionata e uno **squash merge**. → link alle PR

## Architettura, cloud e sicurezza

- [ ] **12. DevSecOps:** descrivere logging, monitoraggio, gestione segreti e accessi, anche senza realizzare tutto. → `docs/devsecops.md`
- [ ] **13. Architettura:** valutare SOA/microservizi e scegliere una soluzione adatta, senza complicare troppo. → `docs/architettura.md`
- [ ] **14. XaaS:** indicare se e dove utilizziamo IaaS, PaaS, SaaS; motivare le scelte. → `docs/scelte-tecnologiche.md`
- [ ] **15. Risorse dinamiche:** provare VM o container per eseguire l'app. → demo + `docs/evidenze.md`
- [ ] **16. Docker:** preparare Dockerfile e un'immagine con versione. → `Dockerfile` + demo
- [ ] **17. Orchestrazione:** mostrare Docker Compose **oppure** Kubernetes. → `compose.yaml` + demo

## Build e pipeline

- [ ] **18. CI su Main:** pipeline attivata automaticamente sui push su `Main` dopo il merge delle PR. → `.github/workflows/ci.yml` + esecuzione su GitHub
- [ ] **19. Configurazione versionata:** tenere Dockerfile, Compose e pipeline nel repository. → file nel repository
- [ ] **20. Build automatica:** usare Maven **oppure** Gradle per compilare l'app. → `pom.xml` + log build
- [ ] **21. Unit test:** almeno un test automatico eseguito dalla build. → `src/test/java/` + log
- [ ] **22. Tool CI/CD:** GitHub Actions **oppure** Jenkins e motivazione della scelta. → `.github/workflows/ci.yml` + `docs/ci-cd.md`
- [ ] **23. Bonus (facoltativo):** deployment automatico su ambiente di prova/staging. **Non obbligatorio.**
- [ ] **24. Monitoraggio:** controllare risultati di build, test e avvio dei container. → `docs/evidenze.md`

## Presentazione finale

- [ ] **25. Documentazione breve:** architettura, SDP, CI/CD e scelte tecnologiche. → documenti in `docs/`
- [ ] **26. Log:** conservare estratti di output della build, della pipeline e del container (senza dati segreti). → `docs/evidenze.md`
- [ ] **27. Demo finale:** far vedere che l'app parte e funziona in container o cloud. → istruzioni nel `README.md`
- [ ] **28. Retrospettiva:** dire cosa ha funzionato, cosa è stato difficile e cosa miglioreremmo. → `docs/retrospettiva.md`
- [ ] **29. Alternative opzionali:** citare tecnologie possibili e motivare perché non le abbiamo scelte. → `docs/scelte-tecnologiche.md`
- [ ] **30. Generazione automatica:** indicare quali parti si potrebbero generare da modelli o dati (es. pipeline, Dockerfile, servizi). → `docs/generazione-automatica.md`

**Da non dimenticare:** il professore ha scritto che la valutazione considera il rispetto di ogni punto obbligatorio almeno una volta. Meglio un'app piccola e ben dimostrata che molte funzionalità non verificate.
