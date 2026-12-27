# syntax=docker/dockerfile:1
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /build
COPY pom.xml .
COPY src src
# the tests run in the CI pipeline before the images are built
RUN --mount=type=cache,id=smart-parking-m2,target=/root/.m2,sharing=locked mvn -B -q package -DskipTests

FROM eclipse-temurin:17-jre-alpine
RUN adduser -D app
USER app
WORKDIR /app
COPY --from=build /build/target/app.jar app.jar
EXPOSE 8081
HEALTHCHECK --interval=5s --timeout=3s --start-period=60s --retries=10 CMD wget -qO- http://localhost:8081/actuator/health || exit 1
# short DNS cache: a restarted container can get a new address
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=60", "-Dsun.net.inetaddr.ttl=2", "-Dsun.net.inetaddr.negative.ttl=1", "-jar", "app.jar"]
