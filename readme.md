# Spring PetClinic Sample Application

[![Java CI on main branch](https://github.com/spring-petclinic/spring-framework-petclinic/actions/workflows/maven-build-main.yml/badge.svg)](https://github.com/spring-petclinic/spring-framework-petclinic/actions/workflows/maven-build-main.yml)
[![Quality Gate Status](https://sonarcloud.io/api/project_badges/measure?project=spring-petclinic_spring-framework-petclinic&metric=alert_status)](https://sonarcloud.io/dashboard?id=spring-petclinic_spring-framework-petclinic)
[![Coverage](https://sonarcloud.io/api/project_badges/measure?project=spring-petclinic_spring-framework-petclinic&metric=coverage)](https://sonarcloud.io/dashboard?id=spring-petclinic_spring-framework-petclinic)

This Spring team-approved fork of [Spring PetClinic](https://github.com/spring-projects/spring-petclinic) demonstrates a three-layer architecture: web, service, and repository. It uses Java 21, Spring Boot 4.1, Thymeleaf, and Spring Data JPA.

## Run locally

Install a Java 21 JDK and Git. Use the included Maven Wrapper; a separate Maven installation and servlet container are not required.

```sh
git clone https://github.com/spring-petclinic/spring-framework-petclinic.git
cd spring-framework-petclinic
./mvnw spring-boot:run
```

On Windows, use `.\mvnw.cmd spring-boot:run`.

Open [http://localhost:8080/](http://localhost:8080/). The default H2 database starts with sample data and discards changes when the application stops. The vets directory is available at `/vets`, `/vets.json`, and `/vets.xml`.

### Build and run the executable JAR

```sh
./mvnw -B verify
java -jar target/petclinic.jar
```

To serve under a different port and context path, for example:

```sh
java -jar target/petclinic.jar --server.port=8081 --server.servlet.context-path=/clinic
```

Open [http://localhost:8081/clinic/](http://localhost:8081/).

### Run in Docker

Build the Java 21 application JAR first; the image only packages the runtime and that JAR.

```sh
./mvnw -B verify
docker build -t petclinic:local .
docker run --rm -p 127.0.0.1:8080:8080 petclinic:local
```

Open [http://localhost:8080/](http://localhost:8080/). This starts a local container with the default H2 sample data and does not publish an image.

## Choose a database

Select a Spring Boot profile at runtime, not a Maven build profile. All database choices use the same Spring Data JPA repositories and executable JAR.

| Database | Profile | Initialization |
| --- | --- | --- |
| H2 | `h2` (default) | In memory, with sample data loaded on startup |
| HSQLDB | `hsqldb` | In memory, with sample data loaded on startup |
| MySQL | `mysql` | Prepare a separate database before starting the app |
| PostgreSQL | `postgresql` | Prepare a separate database before starting the app |

For example, to use HSQLDB:

```sh
java -jar target/petclinic.jar --spring.profiles.active=hsqldb
```

### MySQL and PostgreSQL

1. Create an empty `petclinic` database. Before the first run, use an account with schema creation privileges to run the matching `schema.sql` and then `data.sql` against that database. The scripts are in [`src/main/resources/db/mysql`](src/main/resources/db/mysql) and [`src/main/resources/db/postgresql`](src/main/resources/db/postgresql). `data.sql` loads the sample data, including pet types and vets.
2. Give the application account read/write access to the tables and, on PostgreSQL, permission to use their ID sequences.
3. Set `SPRING_DATASOURCE_PASSWORD` in the environment. The application does not ship with a database password. To override the local defaults, set `SPRING_DATASOURCE_URL` and `SPRING_DATASOURCE_USERNAME` in the environment. The defaults are `jdbc:mysql://localhost:3306/petclinic?useUnicode=true` with user `petclinic`, or `jdbc:postgresql://localhost:5432/petclinic` with user `postgres`. Use a dedicated application account rather than a database administrator outside local development.
4. Run `java -jar target/petclinic.jar --spring.profiles.active=mysql` or `java -jar target/petclinic.jar --spring.profiles.active=postgresql`.

The application does not run these scripts at startup for external databases. Do not reapply the demo scripts to a populated database, especially the PostgreSQL schema script, which resets ID sequences. Back up an existing database and check that its schema matches before switching versions.

## Work on the application

- Import [`pom.xml`](pom.xml) as a Maven project in your IDE, select JDK 21, and run `org.springframework.samples.petclinic.PetClinicApplication` as a Java application. The devcontainer includes a Java 21 JDK and forwards port 8080.
- Find templates in [`src/main/resources/templates`](src/main/resources/templates). Static assets live in [`src/main/resources/static`](src/main/resources/static); WebJar dependencies are declared in [`pom.xml`](pom.xml).
- Sass sources are in [`src/main/scss`](src/main/scss). After Sass or Bootstrap changes, run `./mvnw -Pcss generate-resources` to regenerate the checked-in CSS in [`src/main/resources/static/resources/css`](src/main/resources/static/resources/css).
- Run `./mvnw -B verify` before submitting a change.

## Migration from the WAR

- Replace WAR deployment and `jetty:run-war` with `java -jar target/petclinic.jar` or `./mvnw spring-boot:run`. The application starts its own web server.
- Move XML or Maven-profile environment settings to Spring Boot application properties, environment variables, or command-line flags. For a former servlet deployment path, use `server.servlet.context-path`.
- Remove the legacy `jdbc`, `jpa`, and `spring-data-jpa` implementation selectors. Database profiles now select connectivity and initialization only.
- Thymeleaf templates and fragments replace JSP views and custom tags. The vets HTML, JSON, and XML routes remain available.
- Use the [`Dockerfile`](Dockerfile) and the executable JAR instead of the legacy Jib/Jetty WAR image.

## Contributing

Report bugs and suggest improvements in the [issue tracker](https://github.com/spring-petclinic/spring-framework-petclinic/issues). See [other PetClinic forks](https://spring-petclinic.github.io/docs/forks.html) for examples using different stacks. Editor preferences are available in [`.editorconfig`](.editorconfig).
