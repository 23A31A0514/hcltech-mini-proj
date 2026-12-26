# ==============================================================================
# QueueLess – Production Multi-Stage Dockerfile (Spring Boot 3 + Java 21)
# Works on Railway, Render, Koyeb, Fly.io, and Docker Desktop
# ==============================================================================

# Stage 1: Build JAR using Maven + Eclipse Temurin JDK 21
FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /app

# Cache dependencies first
COPY pom.xml .
RUN mvn -B dependency:go-offline

# Copy source and package application (skip tests during image build)
COPY src ./src
RUN mvn -B package -DskipTests

# Stage 2: Minimal runtime image using JRE 21
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

# Run as non-root user for security
RUN addgroup -S spring && adduser -S spring -G spring
USER spring:spring

COPY --from=build /app/target/*.jar app.jar

ENV PORT=8080
ENV JAVA_OPTS="-XX:+UseContainerSupport -XX:MaxRAMPercentage=75.0"

EXPOSE 8080

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -Dserver.port=${PORT:-8080} -jar app.jar"]
