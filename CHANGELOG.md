# Changelog

Notable changes of each version. Modulythe follows [Semantic Versioning](https://semver.org) from 1.0.0. Commits follow
[Conventional Commits](https://www.conventionalcommits.org), and the notes of each
[GitHub release](https://github.com/DevDeNiro/modulythe-core/releases) list every change.

## 1.0.0-RC1 (unreleased)

First release candidate of 1.0, a rebuild of 0.0.1 for Java 25 and Spring Boot 4. Follow the
[migration guide](docs/MIGRATION.md) to upgrade.

### Added

- Auto-configuration of the Spring MVC and WebFlux stacks: no component scan, features conditional on the starters of
  the application, and framework beans that back off when the application declares its own.
- Stateless OAuth2 resource server (JWT or opaque token) with public paths, configurable role claims, `ROLE_` and
  `SCOPE_` authorities, and problem details for 401 and 403 responses.
- RFC 9457 problem details for business exceptions, with the business codes in `errors[].code`.
- `QuerySchema`: typed filters, text searches, sortable properties and maximum page size, rejecting anything else.
- `FilterCriteria`, which translates filters into R2DBC criteria.
- `ReactiveTechnicalRestClient.exchange` for any method and generic response types.
- JSpecify nullness annotations on every package, checked by NullAway.

### Changed

- Modules renamed `modulythe-*` and packages reorganized by layer.
- `BaseAggregateRoot<ID>`, `BaseEntity<ID>` and `BaseValueObject` designed for immutable aggregates; dates are
  `Instant`s read from `DomainClock`; `UniqueId` is backed by a `UUID`.
- `BusinessException.of(code, message)`, with categories mapped to HTTP statuses.
- Pagination models are records.
- `AbstractR2dbcConverter` only exposes generic converters and rejects ambiguous mappings.

### Removed

- Bean Validation in the domain, `Result`, `Notification`, the `Filter*` classes and `PaginationFactory`.
- The OAuth2 client helpers, replaced by Spring Security OAuth2 Client.
- `ServletTechnicalRestClient`, `UrlValidator`, `EntityMapperUtils`, `JpaMapper`, `AbstractAttributeConverter`,
  `FilterSpecificationBuilder`, `TechnicalException` and the `ErrorResponse` body.

## 0.0.1

Initial version.
