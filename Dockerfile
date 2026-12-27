# Stage-1: Build

FROM maven:3.9-eclipse-temurin-17 AS builder

WORKDIR /app

COPY pom.xml .
RUN mvn dependency:go-offline -B

COPY src ./src
RUN mvn clean package -DskipTests -B && \
    find target -maxdepth 1 -name '*.jar' ! -name '*.original' -exec cp {} /app/app.jar \;

# Stage-2: Runtime

FROM eclipse-temurin:17.0.18_8-jre

WORKDIR /app

RUN groupadd --system app && useradd --system --gid app app

# Copy the JAR from builder stage
COPY --from=builder --chown=app:app /app/app.jar app.jar

USER app

# Expose port (change if your app uses a different one)
EXPOSE 8080

# Run the application
ENTRYPOINT ["java", "-jar", "app.jar"]
