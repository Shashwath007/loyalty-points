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
