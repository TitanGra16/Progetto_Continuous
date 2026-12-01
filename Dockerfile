# Primo stage: compila l'applicazione Java con Maven.
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
RUN mvn --batch-mode --no-transfer-progress -DskipTests package

# Secondo stage: esegue soltanto il JAR compilato.
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/target/continuous-demo-0.1.0.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
