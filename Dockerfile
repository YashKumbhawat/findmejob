# Multi-stage build: compile with the full JDK, run on a slim JRE.
FROM eclipse-temurin:21-jdk AS build
WORKDIR /app

# Cache dependencies in their own layer so a source-only change doesn't re-download them.
COPY .mvn/ .mvn
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw dependency:go-offline -B

COPY src ./src
RUN ./mvnw clean package -DskipTests

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/target/findmejob-0.0.1-SNAPSHOT.jar app.jar

EXPOSE 8080
# Render's free tier gives the container 512MB total; an unconstrained JVM can default
# to a heap large enough to starve/OOM-stall startup before Tomcat ever binds a port.
# Serial GC has less overhead than the default on a single-shared-vCPU container.
ENTRYPOINT ["java", "-Xmx350m", "-XX:MaxMetaspaceSize=128m", "-XX:+UseSerialGC", "-jar", "app.jar"]
