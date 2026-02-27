# Stage 1: Define name AS "build"
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn dependency:go-offline
COPY src /app/src
RUN mvn clean package -DskipTests

# Stage 2: Create the final runtime image
FROM mcr.microsoft.com/openjdk/jdk:25-ubuntu AS runtime
WORKDIR /app
# FIX: Change --from=builder to --from=build
COPY --from=build /app/target/*.jar app.jar
ENTRYPOINT ["java", "-jar", "app.jar"]