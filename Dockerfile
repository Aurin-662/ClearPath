
FROM maven:3.9.15-eclipse-temurin-25 AS build

WORKDIR /build

COPY pom.xml .
COPY src ./src

RUN mvn -B -DskipTests package


FROM eclipse-temurin:25-jre

WORKDIR /app

# Install curl for Docker health checks
RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/*

COPY --from=build --chown=10001:10001 /build/target/clearpath-1.0.0.jar clearpath.jar

USER 10001:10001

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "clearpath.jar"]
