# ===================================================================
# Stage 1: Build & Package (Java 21 JDK + Maven Wrapper)
# ===================================================================
FROM eclipse-temurin:21-jdk-alpine AS builder

WORKDIR /app

# Install bash for the Maven Wrapper script
RUN apk add --no-cache bash

# Copy Maven Wrapper and POM first to leverage Docker layer caching
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN chmod +x mvnw

# Pre-fetch project dependencies offline
RUN ./mvnw dependency:go-offline -B

# Copy application source code and compile
COPY src ./src
RUN ./mvnw clean package -DskipTests -B

# ===================================================================
# Stage 2: Minimal Production Runtime (Java 21 JRE + Non-Root User)
# ===================================================================
FROM eclipse-temurin:21-jre-alpine AS runner

# Create dedicated non-root application user and group for security
RUN addgroup -S appgroup && adduser -S appuser -G appgroup

WORKDIR /app

# Copy built executable JAR from builder stage
COPY --from=builder /app/target/HelpDesk-1.0.jar app.jar

# Enforce secure file ownership
RUN chown -R appuser:appgroup /app

# Switch to non-root user
USER appuser

# Render dynamically injects $PORT (default to 8080)
ENV PORT=8080
EXPOSE 8080

# Conservative JVM memory ergonomics for Render Free Tier (512 MB total RAM):
# - MaxRAMPercentage=70.0 limits heap to ~358 MB, reserving ~154 MB for Metaspace, thread stacks, and OS
# - InitialRAMPercentage=40.0 sets starting heap to ~205 MB for fast startup without thrashing
# - Xss256k reduces thread stack size from default 1MB, minimizing memory footprint per thread
# - ExitOnOutOfMemoryError ensures immediate container restart rather than hangs
# - java.awt.headless=true prevents headless graphics subsystem overhead
ENV JAVA_OPTS="-XX:MaxRAMPercentage=70.0 -XX:InitialRAMPercentage=40.0 -Xss256k -XX:+ExitOnOutOfMemoryError -Djava.awt.headless=true -Dspring.profiles.active=render"

# Execute application using Render's dynamic port and binding to 0.0.0.0
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -Dserver.port=${PORT} -Dserver.address=0.0.0.0 -jar app.jar"]
