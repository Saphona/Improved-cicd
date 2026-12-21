# Spring Boot web application

A small Spring Boot 3 / Java 17 MVC application (Thymeleaf view) used as the payload for the
CI/CD pipeline in the repository root. Actuator exposes `/actuator/health` and `/actuator/prometheus`.

```bash
mvn verify                                  # build, test, coverage report
java -jar target/spring-boot-web.jar        # http://localhost:8080
docker build -t spring-boot-app:local .
docker run --rm -p 8080:8080 spring-boot-app:local
```

Tests live in `src/test/java`; the JaCoCo report is written to `target/site/jacoco`.
See the [root README](../README.md) for the pipeline.
