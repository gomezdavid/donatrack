# ==========================
# Etapa 1: Build de Maven
# ==========================
FROM maven:3.9.6-eclipse-temurin-21 AS builder
WORKDIR /app

# nombre del directorio físico del servicio
ARG SERVICE_NAME=backend/discovery-service

COPY . .

# -pl: solo este servicio, -am: y lo que necesite
RUN mvn clean package -pl ${SERVICE_NAME} -am -Dmaven.test.skip=true

# ==========================
# Etapa 2: Imagen final (solo el JAR)
# ==========================
FROM eclipse-temurin:21-jre
WORKDIR /app

ARG SERVICE_NAME=backend/discovery-service

COPY --from=builder /app/${SERVICE_NAME}/target/*.jar app.jar

EXPOSE 8761
ENTRYPOINT ["java", "-jar", "app.jar"]
