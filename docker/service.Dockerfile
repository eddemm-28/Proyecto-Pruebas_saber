# Dockerfile genérico para los microservicios Spring Boot (A05).
# Se construye desde la raíz del repo:  docker build -f docker/service.Dockerfile --build-arg MODULE=user-service .

# ---------- Etapa 1: compilación ----------
FROM maven:3.9-eclipse-temurin-17 AS build
ARG MODULE
WORKDIR /workspace

# Primero solo los pom.xml para aprovechar la caché de dependencias
COPY pom.xml .
COPY common-events/pom.xml common-events/
COPY common-security/pom.xml common-security/
COPY review-service/pom.xml review-service/
COPY api-gateway/pom.xml api-gateway/
COPY user-service/pom.xml user-service/
COPY question-service/pom.xml question-service/
COPY simulation-service/pom.xml simulation-service/
COPY tracking-service/pom.xml tracking-service/
COPY swing-client/pom.xml swing-client/


COPY common-events/src common-events/src
COPY common-security/src common-security/src
COPY ${MODULE}/src ${MODULE}/src
RUN --mount=type=cache,target=/root/.m2 mvn -B -q -pl ${MODULE} -am package -DskipTests \
    && cp ${MODULE}/target/${MODULE}-*.jar /workspace/app.jar

# ---------- Etapa 2: ejecución ----------
FROM maven:3.9-eclipse-temurin-17
RUN useradd --system --no-create-home app
USER app
WORKDIR /app
COPY --from=build /workspace/app.jar app.jar
ENV JAVA_OPTS="-XX:MaxRAMPercentage=75 -XX:+UseG1GC"
EXPOSE 8080
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]


