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
- Query schemas: the filters, text searches, sorts and page size a client may request, typed and translated into Spring
  Data pagination and R2DBC criteria.
- Spring MVC and WebFlux auto-configuration: stateless OAuth2 resource server (JWT or opaque token) with public paths,
  roles and scopes, and RFC 9457 problem details for business and security errors.
- Shared Logback defaults with trace correlation and a structured JSON appender.

## Technology Stack

- Java 25
- Spring Boot 4, Spring Security 7, Spring Data

## Modules

- `modulythe-domain`: entities, value objects, aggregate roots, domain events, business errors and pagination models.
- `modulythe-application`: authenticated user, token claims mapping and query schemas.
- `modulythe-infrastructure`: problem details mapping, security properties, Spring Data pagination mapping, `LIKE`
  wildcard escaping and Logback defaults.
- `modulythe-servlet`: Spring MVC auto-configuration (OAuth2 resource server, problem details).
- `modulythe-reactive`: WebFlux auto-configuration (OAuth2 resource server, problem details), R2DBC filter criteria and
  REST client.

## Usage

All modules share the same version. `modulythe-servlet` and `modulythe-reactive` are auto-configured: no component
scan is needed, and every feature depends on the starters the application already uses.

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

Integration, configuration properties, query schemas and the REST client are described in
[CONFIGURATION.md](docs/CONFIGURATION.md).

## Inspiration

This project is inspired by the work of Chris Richardson, in particular
[eventuate-tram-core](https://github.com/eventuate-tram/eventuate-tram-core).

## Contributing

Contributions are welcome!
