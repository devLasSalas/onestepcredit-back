# ---------------------------------------------------------------------------
# Imagen de la API. Multi-etapa: se compila con Maven y se ejecuta sobre un JRE,
# de modo que la imagen final no arrastra el JDK ni el repositorio de Maven.
# ---------------------------------------------------------------------------

# --- Etapa 1: compilacion ---
FROM maven:3.9-eclipse-temurin-17 AS build

WORKDIR /build

# Las dependencias se resuelven en una capa aparte: mientras el pom no cambie,
# Docker reutiliza la cache y no vuelve a descargar medio Maven Central en cada
# despliegue.
COPY pom.xml .
RUN mvn -B dependency:go-offline

COPY src ./src
RUN mvn -B clean package -DskipTests

# --- Etapa 2: ejecucion ---
FROM eclipse-temurin:17-jre-alpine

WORKDIR /app

# Usuario sin privilegios: si alguien logra ejecutar codigo dentro del
# contenedor, no lo hace como root.
RUN addgroup -S onestep && adduser -S onestep -G onestep

COPY --from=build /build/target/*.jar app.jar
RUN chown onestep:onestep app.jar

USER onestep

EXPOSE 8080

# `MaxRAMPercentage` en lugar de un `-Xmx` fijo: la JVM se ajusta al limite de
# memoria del contenedor, que en los planes gratuitos es pequeno y variable.
ENV JAVA_OPTS="-XX:MaxRAMPercentage=75.0 -XX:+UseSerialGC -Djava.security.egd=file:/dev/./urandom"

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar app.jar"]
