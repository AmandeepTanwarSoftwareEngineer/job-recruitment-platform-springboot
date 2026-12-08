# One Dockerfile for every service. Pick the service with the SERVICE build argument:
#   docker build --build-arg SERVICE=auth-service -t jobportal-auth-service .
# (docker-compose.yml does this for each service.)

# ---------- Stage 1: build the service's jar ----------
FROM eclipse-temurin:21-jdk AS build
WORKDIR /app
ARG SERVICE

# Maven needs every module's pom.xml to read the project, even the ones it does not build.
COPY mvnw pom.xml ./
COPY .mvn .mvn
COPY common/pom.xml common/
COPY gateway/pom.xml gateway/
COPY auth-service/pom.xml auth-service/
COPY candidate-service/pom.xml candidate-service/
COPY job-service/pom.xml job-service/
COPY application-service/pom.xml application-service/
COPY notification-service/pom.xml notification-service/
RUN sed -i 's/\r$//' mvnw && chmod +x mvnw

COPY common/src common/src
COPY ${SERVICE}/src ${SERVICE}/src
# -pl builds only this service, -am also builds the common module it needs.
# The cache mount keeps downloaded Maven dependencies between builds.
RUN --mount=type=cache,target=/root/.m2,sharing=locked \
    ./mvnw -q -B -pl ${SERVICE} -am -DskipTests package

# ---------- Stage 2: small runtime image ----------
FROM eclipse-temurin:21-jre
WORKDIR /app
ARG SERVICE

RUN useradd --system --no-create-home appuser
COPY --from=build /app/${SERVICE}/target/${SERVICE}-*.jar app.jar
USER appuser

ENTRYPOINT ["java", "-jar", "app.jar"]
