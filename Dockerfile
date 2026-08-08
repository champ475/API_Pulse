# --- Build stage ---
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -B dependency:go-offline
COPY src ./src
RUN mvn -B clean package -DskipTests

# --- Runtime stage ---
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
RUN addgroup -S apipulse && adduser -S apipulse -G apipulse
COPY --from=build /app/target/api-pulse.jar app.jar
USER apipulse
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
