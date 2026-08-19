
# # JVM tuning for containers
# ENV JAVA_OPTS="-XX:+UseContainerSupport \
#                -XX:MaxRAMPercentage=75.0 \
#                -XX:+UseG1GC \
#                -Djava.security.egd=file:/dev/./urandom"



# HEALTHCHECK --interval=30s --timeout=5s --start-period=20s --retries=3 \
#   CMD wget -qO- http://localhost:8081/actuator/health || exit 1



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

COPY --from=builder /app/target/auth-service.jar app.jar

USER cinemax

EXPOSE 8081

ENTRYPOINT ["java", "-XX:+UseContainerSupport", "-XX:MaxRAMPercentage=75.0", "-jar", "app.jar"]