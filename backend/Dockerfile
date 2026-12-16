# Multi-stage build for SIGEA Spring Boot with Java 21 LTS
FROM docker.io/library/maven:3.9.8-eclipse-temurin-21-alpine AS builder

WORKDIR /build

# Copy backend pom.xml and source code
COPY pom.xml ./pom.xml
COPY src ./src

# Build production jar and extract layered contents with Spring Boot 3.3 tools
RUN mvn clean package -DskipTests -B \
    && cp target/sigea-backend-*.jar app.jar \
    && java -Djarmode=tools -jar app.jar extract --layers --destination extracted \
    && mkdir -p extracted/dependencies extracted/spring-boot-loader extracted/snapshot-dependencies extracted/application

# Minimal runtime stage with Eclipse Temurin 21 JRE Alpine
FROM docker.io/library/eclipse-temurin:21-jre-alpine

WORKDIR /app

# Create a non-privileged user for clinical-grade security
RUN addgroup -S sigea && adduser -S sigea -G sigea
USER sigea:sigea

# Copy extracted layers from builder (least volatile to most volatile)
COPY --from=builder --chown=sigea:sigea /build/extracted/dependencies/ ./
COPY --from=builder --chown=sigea:sigea /build/extracted/spring-boot-loader/ ./
COPY --from=builder --chown=sigea:sigea /build/extracted/snapshot-dependencies/ ./
COPY --from=builder --chown=sigea:sigea /build/extracted/application/ ./

# Expose default port
EXPOSE 8080

# Environment variables with sensible cloud defaults
ENV PORT=8080
ENV JAVA_TOOL_OPTIONS="-XX:+UseSerialGC -XX:TieredStopAtLevel=1 -Xss512k -XX:MaxRAMPercentage=75.0 -Djava.security.egd=file:/dev/./urandom -Dfile.encoding=UTF-8"

# Entry point execution using extracted thin JAR and unpacked dependencies
ENTRYPOINT ["java", "-jar", "app.jar"]
