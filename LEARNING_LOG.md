# Learning Log: Loyalty Points

A short note for each step: what was built, and why.

## Step 01: Maven project skeleton

**What was built**

- `pom.xml`: describes the project and the libraries it needs. It is like `pyproject.toml` in Python.
- Maven Wrapper (`mvnw`, `mvnw.cmd`, `.mvn/wrapper/maven-wrapper.properties`): small scripts that download and run Maven 3.9.11.
- `.gitignore`: keeps build output, secrets, local databases and editor settings out of Git.
- `.gitattributes`: keeps line endings correct on Windows, Mac and Linux.

**Why**

- The Spring Boot parent (3.5.16) picks library versions that work together, so we do not choose each one by hand.
- The wrapper means nobody has to install Maven, and everyone builds with the same version.
- We add only what we need now. The Spring Boot plugin waits for Step 02, because it needs a main class.

**How it was checked**

- `.\mvnw.cmd --version` shows Maven 3.9.11 and Java 21.
- `.\mvnw.cmd clean verify` ends in BUILD SUCCESS. "No tests to run" and the empty JAR warning are normal, because there is no Java code yet.
- `.\mvnw.cmd dependency:tree` shows Spring Boot 3.5.16.

## Step 02: Runnable app with a health endpoint

**What was built**

- `LoyaltyPointsApplication`: the main class that starts the app and its built-in Tomcat web server.
- `HealthController` and `HealthResponse`: `GET /api/health` returns `{"status":"UP","application":"loyalty-points"}`.
- `application.properties`: the app's name and port (8080).
- `spring-boot-maven-plugin` in `pom.xml`: packs our code, the libraries and Tomcat into one runnable jar.
- Two tests: one checks that the whole app starts, the other checks the endpoint's response.

**Why**

- A tiny endpoint proves that everything works together before we add real features.
- The controller handles the web request and the record holds the data. Keeping them apart makes each one easy to change.
- Spring Boot Actuator has a ready-made health check. We wrote our own to learn how a controller works.

**How it was checked**

- `.\mvnw.cmd clean verify` ran 2 tests with no failures and ended in BUILD SUCCESS.
- The packaged jar was started with `java -jar`, and `curl.exe -i http://localhost:8080/api/health` returned 200 with the expected JSON.
- The app was then stopped, and port 8080 was free again.
