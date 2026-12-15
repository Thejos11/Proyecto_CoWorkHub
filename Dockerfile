# Etapa de construccion: imagen oficial con Maven + JDK 21
FROM maven:3.9.9-eclipse-temurin-21 AS builder

WORKDIR /app

# Copiar archivos de Maven y descargar dependencias
COPY pom.xml .
RUN mvn dependency:go-offline -B -q

# Copiar codigo fuente y compilar (con pruebas)
COPY src ./src
RUN mvn package -B

# Imagen runtime
FROM eclipse-temurin:21-jre

WORKDIR /app

COPY --from=builder /app/target/coworkhub-1.0.0.jar app.jar

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
