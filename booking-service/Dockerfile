# Dockerfile di booking-service (Issue #11).
# Il contesto di build e' la RADICE della repository, perche' servono il Maven Wrapper
# e il POM padre (kartplay-parent):
#   docker build -f booking-service/Dockerfile -t kartplay/booking-service:0.1.0-SNAPSHOT .

# ---------- Stage 1: compilazione con JDK 21 e Maven Wrapper (test eseguiti prima, con mvnw verify) ----------
FROM eclipse-temurin:21.0.13_9-jdk-noble AS build
WORKDIR /workspace

# Wrapper, POM padre e POM del modulo: strati che cambiano di rado e restano in cache.
COPY mvnw pom.xml ./
COPY .mvn/ .mvn/
COPY booking-service/pom.xml booking-service/pom.xml
# Su Windows i file di testo possono avere terminatori CRLF: li normalizziamo e rendiamo
# eseguibile il wrapper, cosi' l'immagine si costruisce allo stesso modo su tutti i PC.
RUN sed -i 's/\r$//' mvnw .mvn/wrapper/maven-wrapper.properties && chmod +x mvnw

# Si costruisce solo questo modulo, partendo dal suo POM: il POM padre viene trovato
# tramite ../pom.xml, quindi l'immagine non dipende dagli altri moduli del reactor.
# Scarica in anticipo plugin e dipendenze (strato riusato se i POM non cambiano).
RUN ./mvnw --batch-mode --no-transfer-progress -f booking-service/pom.xml dependency:go-offline

# Sorgenti del modulo, poi compilazione e creazione del JAR eseguibile.
# -DskipTests (decisione del gruppo): i test vengono compilati ma NON eseguiti qui.
# Tutti i test si eseguono PRIMA della build delle immagini con "mvnw clean verify"
# (in locale e nella CI, Issue #12): i test con Testcontainers devono avviare un
# container MySQL, cosa che non e' possibile dentro "docker build".
COPY booking-service/src booking-service/src
RUN ./mvnw --batch-mode --no-transfer-progress -f booking-service/pom.xml -DskipTests package

# ---------- Stage 2: esecuzione con la sola JRE 21 ----------
FROM eclipse-temurin:21.0.13_9-jre-noble
WORKDIR /app

# Utente di sistema senza privilegi: il servizio non gira come root.
RUN useradd --system --no-create-home --shell /usr/sbin/nologin spring
COPY --from=build /workspace/booking-service/target/booking-service-*.jar app.jar
USER spring

# Nel container tutti i servizi ascoltano sulla porta interna 8080 (docs/architecture.md);
# la porta pubblicata sull'host (8082 per booking-service) si sceglie con "docker run -p" o Compose.
ENV SERVER_PORT=8080
EXPOSE 8080

# Controllo di salute: Docker interroga l'endpoint di Actuator /actuator/health
# (curl e' gia' presente nell'immagine base). Non basta il codice HTTP: Actuator
# risponde 200 anche con stato UNKNOWN, quindi si controlla che il corpo contenga
# esattamente "status":"UP". DOWN e OUT_OF_SERVICE (HTTP 503) e ogni altro stato
# rendono il container "unhealthy". start-period lascia il tempo all'avvio di Spring.
HEALTHCHECK --interval=10s --timeout=3s --start-period=40s --retries=3 \
    CMD curl --fail --silent --show-error --max-time 2 "http://localhost:${SERVER_PORT}/actuator/health" | grep -q '"status":"UP"' || exit 1

# Forma "exec": java e' il processo principale e riceve SIGTERM da "docker stop".
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
