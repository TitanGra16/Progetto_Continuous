# Dockerfile di race-service (Issue #11).
# Il contesto di build e' la RADICE della repository, perche' servono il Maven Wrapper
# e il POM padre (kartplay-parent):
#   docker build -f race-service/Dockerfile -t kartplay/race-service:0.1.0-SNAPSHOT .

# ---------- Stage 1: compilazione e test con JDK 21 e Maven Wrapper ----------
FROM eclipse-temurin:21.0.13_9-jdk-noble AS build
WORKDIR /workspace

# Wrapper, POM padre e POM del modulo: strati che cambiano di rado e restano in cache.
COPY mvnw pom.xml ./
COPY .mvn/ .mvn/
COPY race-service/pom.xml race-service/pom.xml
# Su Windows i file di testo possono avere terminatori CRLF: li normalizziamo e rendiamo
# eseguibile il wrapper, cosi' l'immagine si costruisce allo stesso modo su tutti i PC.
RUN sed -i 's/\r$//' mvnw .mvn/wrapper/maven-wrapper.properties && chmod +x mvnw

# Si costruisce solo questo modulo, partendo dal suo POM: il POM padre viene trovato
# tramite ../pom.xml, quindi l'immagine non dipende dagli altri moduli del reactor.
# Scarica in anticipo plugin e dipendenze (strato riusato se i POM non cambiano).
RUN ./mvnw --batch-mode --no-transfer-progress -f race-service/pom.xml dependency:go-offline

# Sorgenti del modulo, poi compilazione, test e creazione del JAR eseguibile.
# I test NON vengono saltati.
COPY race-service/src race-service/src
RUN ./mvnw --batch-mode --no-transfer-progress -f race-service/pom.xml package

# ---------- Stage 2: esecuzione con la sola JRE 21 ----------
FROM eclipse-temurin:21.0.13_9-jre-noble
WORKDIR /app

# Utente di sistema senza privilegi: il servizio non gira come root.
RUN useradd --system --no-create-home --shell /usr/sbin/nologin spring
COPY --from=build /workspace/race-service/target/race-service-*.jar app.jar
USER spring

# Nel container tutti i servizi ascoltano sulla porta interna 8080 (docs/architecture.md);
# la porta pubblicata sull'host (8083 per race-service) si sceglie con "docker run -p" o Compose.
ENV SERVER_PORT=8080
EXPOSE 8080

# Forma "exec": java e' il processo principale e riceve SIGTERM da "docker stop".
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
