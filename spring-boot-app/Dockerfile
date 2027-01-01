# ---------- build stage ----------
FROM maven:3.10.2-eclipse-temurin-27 AS build
WORKDIR /src
COPY pom.xml .
RUN mvn -B -ntp dependency:go-offline
COPY src ./src
# Tests already ran in the pipeline; skip them (and coverage) here
RUN mvn -B -ntp clean package -DskipTests -Djacoco.skip=true

# ---------- runtime stage ----------
FROM eclipse-temurin:17-jre-alpine
RUN apk upgrade --no-cache
RUN addgroup -S -g 10001 app && adduser -S -u 10001 -G app app
WORKDIR /opt/app
COPY --from=build /src/target/spring-boot-web.jar app.jar
USER 10001
EXPOSE 8080
HEALTHCHECK --interval=30s --timeout=3s --start-period=30s \
  CMD wget -qO- http://localhost:8080/actuator/health || exit 1
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "app.jar"]
