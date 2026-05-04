# =========================================
# Etapa 1: build con Maven
# =========================================
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /workspace
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
RUN mvn -B -q -DskipTests package

# =========================================
# Etapa 2: imagen ejecutable
# =========================================
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /workspace/target/turnix.jar app.jar

# Variables de entorno por defecto (puedes sobreescribirlas en el deploy)
ENV PORT=8080
EXPOSE 8080

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
