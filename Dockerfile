# Production container for the High-Precision Bond Pricing Engine (Spring Boot).
# Deterministic fixed-point BigDecimal pricing; reproducible Maven build.
#
# Images are pinned by exact version tag. To reach "total" reproducibility,
# replace each tag below with its digest (docker inspect --format='{{index .RepoDigests 0}}' <image>):
#   FROM maven:3.9.6-eclipse-temurin-21@sha256:<builder-digest> AS builder
#   FROM eclipse-temurin:21-jre@sha256:<runtime-digest>
FROM maven:3.9.6-eclipse-temurin-21 AS builder

WORKDIR /build

# Resolve and cache dependencies first so they are cached across builds.
COPY pom.xml ./
RUN mvn -q -DskipTests dependency:go-offline

# Build the application jar and copy the test suite into the builder image.
COPY src ./src
COPY tests ./tests
RUN mvn -q -DskipTests package

# Slim runtime image: only the jar and a JRE are shipped.
FROM eclipse-temurin:21-jre

WORKDIR /app
COPY --from=builder /build/target/bond-pricing-engine.jar /app/app.jar

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
CMD ["--help"]
