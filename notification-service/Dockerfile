
# Build stage
FROM eclipse-temurin:21-jdk AS builder

WORKDIR /app

COPY .mvn .mvn
COPY mvnw .
COPY pom.xml .
RUN chmod +x mvnw

COPY src src

RUN ./mvnw clean package -DskipTests

# Runtime stage
FROM eclipse-temurin:21-jre

RUN groupadd -r cinemax && \
    useradd -r -g cinemax -d /app -s /usr/sbin/nologin cinemax

WORKDIR /app

COPY --from=builder /app/target/notification-service.jar app.jar

USER cinemax

EXPOSE 8084

ENTRYPOINT ["java", "-XX:+UseContainerSupport", "-XX:MaxRAMPercentage=75.0", "-jar", "app.jar"]