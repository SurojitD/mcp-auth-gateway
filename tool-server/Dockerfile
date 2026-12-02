# syntax=docker/dockerfile:1
# Build from the repo root, because the module needs the parent POM:
#   docker build -f tool-server/Dockerfile -t tool-server:0.1.0 .

# ---- Stage 1: build the jar with the Maven wrapper on JDK 21 ----
FROM eclipse-temurin:21-jdk AS build
WORKDIR /src
# The Maven wrapper verifies the .zip distribution's SHA-256; without unzip it would
# fetch the .tar.gz instead, whose checksum differs, and refuse to run.
RUN apt-get update && apt-get install -y --no-install-recommends unzip \
 && rm -rf /var/lib/apt/lists/*

# POMs first, so the dependency download below is cached until a POM changes.
COPY mvnw pom.xml ./
COPY .mvn .mvn
COPY tool-server/pom.xml tool-server/
RUN --mount=type=cache,target=/root/.m2 \
    ./mvnw -B -q -pl tool-server -am dependency:go-offline

COPY tool-server/src tool-server/src
# Tests already ran in `./mvnw verify` before the image build; skip them here.
RUN --mount=type=cache,target=/root/.m2 \
    ./mvnw -B -q -pl tool-server -am package -DskipTests \
 && cp tool-server/target/tool-server-*.jar /src/app.jar

# ---- Stage 2: run on a JRE only (no compiler, no Maven, no source) ----
FROM eclipse-temurin:21-jre
# A fixed numeric non-root user, so Kubernetes can verify runAsNonRoot.
RUN groupadd --system --gid 10001 app \
 && useradd --system --uid 10001 --gid app --no-create-home app
WORKDIR /app
COPY --from=build --chown=10001:10001 /src/app.jar app.jar
USER 10001

EXPOSE 8081
# Heap capped so the JVM fits the 384 Mi pod limit; the Deployment can override this.
ENV JAVA_TOOL_OPTIONS="-Xmx256m -XX:+UseSerialGC -XX:+ExitOnOutOfMemoryError"
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
