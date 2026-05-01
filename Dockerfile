# ============================================================
# Dockerfile multi-stage — optimizado para Alpine (imagen mínima)
# Stage 1: compilación con JDK 21
# Stage 2: runtime sólo con JRE 21 (~80 MB vs ~200 MB con Debian)
# ============================================================

# ─── Stage 1: Build ───────────────────────────────────────────
FROM eclipse-temurin:21-jdk-alpine AS build

WORKDIR /app

# Copiamos el wrapper primero para aprovechar la caché de Docker:
# si sólo cambia el código fuente (no el pom.xml), este layer no se reconstruye.
COPY .mvn .mvn
COPY mvnw pom.xml ./

# Descarga dependencias de forma aislada (optimiza caché de Docker)
RUN ./mvnw -B -q dependency:go-offline -ntp

# Copiamos el código fuente y compilamos (sin tests — se corren en CI)
COPY src ./src
RUN ./mvnw -B -q -DskipTests package -ntp

# ─── Stage 2: Runtime ─────────────────────────────────────────
FROM eclipse-temurin:21-jre-alpine

WORKDIR /app

# Creamos el usuario antes del COPY para poder usar --chown
RUN addgroup -S tenpo && adduser -S tenpo -G tenpo

# --chown garantiza que tenpo sea dueño del JAR desde el build
# Se hace ANTES de USER tenpo para que el chown use el UID correcto
COPY --chown=tenpo:tenpo --from=build /app/target/*.jar app.jar

USER tenpo

EXPOSE 8080

ENV SPRING_PROFILES_ACTIVE=docker

# Exec form sin shell intermedio:
# - JVM recibe SIGTERM directamente (graceful shutdown)
# - Evita problemas de expansión de $JAVA_OPTS en sh de Alpine (busybox)
# - Las flags JVM van como argumentos explícitos, no como variable de entorno
ENTRYPOINT ["java", \
    "-XX:MaxRAMPercentage=75.0", \
    "-XX:+UseG1GC", \
    "-Djava.security.egd=file:/dev/./urandom", \
    "-jar", \
    "/app/app.jar"]
