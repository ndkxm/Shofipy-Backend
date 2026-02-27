# ---- Build stage ----
FROM eclipse-temurin:25-jdk AS build

WORKDIR /app

COPY . .

# 🔥 cấp quyền execute cho mvnw
RUN chmod +x mvnw

RUN ./mvnw clean package -DskipTests

# ---- Run stage ----
FROM eclipse-temurin:25-jre

WORKDIR /app

COPY --from=build /app/target/*.jar app.jar

EXPOSE 9090

ENTRYPOINT ["java","-jar","app.jar"]