<h1><img src="docs/image/img_1.png" alt="Modulythe logo" width="75" style="vertical-align: middle"> modulythe-core</h1>

*(`mod-u-lith`)*

[![CI](https://github.com/DevDeNiro/modulythe-core/actions/workflows/ci.yml/badge.svg)](https://github.com/DevDeNiro/modulythe-core/actions/workflows/ci.yml)
[![License](https://img.shields.io/badge/license-apache2-blue)](LICENSE)

> Building blocks for modular, domain-driven Spring Boot applications on the JVM.

### 🚧 WORK IN PROGRESS 🚧

Versions `0.x` may break between releases, without deprecation period.

## Key Features

- DDD building blocks: entities, value objects, immutable aggregate roots, domain events, `@DDD` annotations and
  categorized business errors. The domain module only depends on Apache Commons Lang and JSpecify.
- Pagination and filtering models, mapped to Spring Data.
- Spring MVC and WebFlux integration: OAuth2 resource server (JWT or opaque token) and global exception handling.
- Shared Logback defaults with trace correlation and a structured JSON appender.

## Technology Stack

- Java 25
- Spring Boot 4, Spring Security 7, Spring Data

## Modules

- `modulythe-domain`: entities, value objects, aggregate roots, domain events, business errors and pagination models.
- `modulythe-application`: authenticated user, token claims mapping and pagination factory.
- `modulythe-infrastructure`: Spring Data pagination mapping, `LIKE` wildcard escaping, error response and Logback
  defaults.
- `modulythe-servlet`: Spring MVC security (OAuth2 resource server) and exception handling.
- `modulythe-reactive`: WebFlux security (OAuth2 resource server), exception handling, R2DBC filter criteria and REST
  client.

## Usage

All modules share the same version:

```xml
<dependency>
    <groupId>com.modulythe.framework</groupId>
    <artifactId>modulythe-domain</artifactId>
    <version>${modulythe.version}</version>
</dependency>
```

## Building

Prerequisites: JDK 25 or higher. The Maven Wrapper is included.

```bash
# Build, run the tests and check the coverage of every module
./mvnw verify

# Install the modules into the local Maven repository (~/.m2)
./mvnw install

# Build a single module and the modules it depends on
./mvnw verify -pl modulythe-domain -am

# Run a single test class or method
./mvnw test -pl modulythe-domain -Dtest=UniqueIdTest
./mvnw test -pl modulythe-domain -Dtest=UniqueIdTest#rebuildsFromItsCanonicalForm
```

Test reports are written to `<module>/target/surefire-reports/` and coverage reports to
`<module>/target/site/jacoco/index.html`.

## Documentation

Configuration properties are described in [CONFIGURATION.md](docs/CONFIGURATION.md).

## Inspiration

This project is inspired by the work of Chris Richardson, in particular
[eventuate-tram-core](https://github.com/eventuate-tram/eventuate-tram-core).

## Contributing

Contributions are welcome!
