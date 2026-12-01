<h1><img src="docs/image/img_1.png" alt="Modulythe logo" width="75" style="vertical-align: middle"> modulythe-core</h1>

*(`mod-u-lith`)*

[![CI](https://github.com/DevDeNiro/modulythe-core/actions/workflows/ci.yml/badge.svg)](https://github.com/DevDeNiro/modulythe-core/actions/workflows/ci.yml)
[![License](https://img.shields.io/badge/license-apache2-blue)](LICENSE)

> Building blocks for modular, domain-driven Spring Boot applications on the JVM.

> [!NOTE]
> `1.0.0-RC1` is a release candidate: feedback is welcome before 1.0.0, from which the API follows semantic versioning.
> Coming from 0.0.1? Read the [migration guide](docs/MIGRATION.md).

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
- `modulythe-reactive`: WebFlux auto-configuration (OAuth2 resource server, problem details), R2DBC helpers (filter
  criteria, pages, value converters) and REST client.

## Usage

All modules share the same version. `modulythe-servlet` and `modulythe-reactive` are auto-configured: no component
scan is needed, and every feature depends on the starters the application already uses. See
[Getting started](docs/CONFIGURATION.md#getting-started).

```xml
<dependency>
    <groupId>com.modulythe.framework</groupId>
    <artifactId>modulythe-reactive</artifactId>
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

The build fails on any compiler warning, on a line coverage below 90% and on null-safety violations: Error Prone and
NullAway check the JSpecify annotations, with the compiler options of `.mvn/jvm.config`. IntelliJ IDEA imports skip this
`nullaway` profile, which needs these options: run `./mvnw verify` before pushing.

## Releasing

Pull request titles follow [Conventional Commits](https://www.conventionalcommits.org): squash merges turn them into the
release notes. To release a version:

```bash
./mvnw versions:set -DnewVersion=1.0.0 -DgenerateBackupPoms=false -DprocessAllModules=true
git commit -am "chore: release 1.0.0" && git tag v1.0.0 && git push --atomic origin main v1.0.0
```

The `Release to Maven Central` workflow checks that the tag matches the version, deploys the signed artifacts, then
drafts the GitHub release. Publish the deployment on Maven Central and the release on GitHub, update the
[changelog](CHANGELOG.md), and set the next `-SNAPSHOT` version.

## Documentation

- [Reference](docs/CONFIGURATION.md): integration, configuration properties, security, errors, queries, R2DBC and
  outbound calls.
- [Migration guide](docs/MIGRATION.md) from 0.0.1.
- [Changelog](CHANGELOG.md) and [security policy](SECURITY.md).

## Inspiration

This project is inspired by the work of Chris Richardson, in particular
[eventuate-tram-core](https://github.com/eventuate-tram/eventuate-tram-core).

## Contributing

Contributions are welcome!
