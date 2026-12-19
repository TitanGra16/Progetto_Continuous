# Dockerfile del frontend di Kart Play (Issue #11).
# Nginx serve soltanto i file statici di frontend/ (HTML, CSS e JavaScript):
# nessun reverse proxy, il browser chiama direttamente le API dei servizi.
# Il contesto di build e' la cartella frontend/:
#   docker build -t kartplay/frontend:0.1.0-SNAPSHOT frontend

# Immagine ufficiale Nginx in variante "unprivileged": il processo gira come utente
# non root (nginx, uid 101) e ascolta sulla porta 8080. Tag fissato per riproducibilita'.
FROM nginxinc/nginx-unprivileged:1.30.6-alpine3.24

# Sostituisce la configurazione predefinita con quella del progetto.
COPY nginx.conf /etc/nginx/conf.d/default.conf

# Solo i file che il browser deve ricevere (niente README, Dockerfile o nginx.conf).
# *.html copia tutte le pagine, senza modificare il Dockerfile a ogni nuova pagina.
COPY *.html /usr/share/nginx/html/
COPY css/ /usr/share/nginx/html/css/
COPY js/ /usr/share/nginx/html/js/

# Porta interna del container (docs/architecture.md: frontend su localhost:8080).
EXPOSE 8080

# Controllo di salute: la pagina principale deve essere servita (wget e' nell'immagine).
HEALTHCHECK --interval=10s --timeout=3s --start-period=5s --retries=3 \
    CMD wget --quiet --spider http://127.0.0.1:8080/index.html || exit 1
