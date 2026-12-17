# Primo stage: compila l'applicazione Java con Maven.
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
# La demo è il modulo Maven temporaneo "demo" e si costruisce da sola dal suo POM.
COPY demo/pom.xml demo/pom.xml
COPY demo/src demo/src
RUN mvn --batch-mode --no-transfer-progress -f demo/pom.xml -DskipTests package

# Secondo stage: esegue soltanto il JAR compilato.
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/demo/target/continuous-demo-0.1.0.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
