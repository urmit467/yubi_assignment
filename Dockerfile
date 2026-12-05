# Production container for the High-Precision Bond Pricing Engine (Spring Boot).
# Deterministic fixed-point BigDecimal pricing; reproducible Maven build.
FROM maven:3.9.6-eclipse-temurin-21 AS builder

WORKDIR /build

# Resolve and cache dependencies first so they are cached across builds.
COPY backend/pom.xml ./
RUN mvn -q -DskipTests dependency:go-offline

# Build the application jar.
COPY backend/src ./src
RUN mvn -q -DskipTests package

# Slim runtime image: only the jar and a JRE are shipped.
FROM eclipse-temurin:21-jre

WORKDIR /app
COPY --from=builder /build/target/bond-pricing-engine.jar /app/app.jar

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
CMD ["--help"]
