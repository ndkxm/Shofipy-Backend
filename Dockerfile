# Stage 1: Build the application using a Maven image
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn dependency:go-offline
COPY src /app/src
RUN mvn clean package -DskipTests

# Stage 2: Create the final runtime image
# Use a minimal JRE image for the final application
FROM mcr.microsoft.com/openjdk/jdk:25-ubuntu AS runtime
WORKDIR /app
# Copy the JAR file from the builder stage
COPY --from=builder /app/target/*.jar app.jar
ENTRYPOINT ["java", "-jar", "app.jar"]
