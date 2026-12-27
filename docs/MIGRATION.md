# Migrating from 0.0.1 to 1.0

Modulythe 1.0 is a rebuild of 0.0.1 for Java 25 and Spring Boot 4: modules, packages and APIs changed without
deprecation period. Migrate in the order of this guide, then let the compiler list what remains.

## 1. Dependencies

Requirements: Java 25, Spring Boot 4.2 (Spring Framework 7, Spring Security 7). The group id stays
`com.modulythe.framework`; the artifacts are renamed:

| 0.0.1                     | 1.0                         |
|---------------------------|-----------------------------|
| `domain-core`             | `modulythe-domain`          |
| `application-core`        | `modulythe-application`     |
| `infrastructure-common`   | `modulythe-infrastructure`  |
| `infrastructure-servlet`  | `modulythe-servlet`         |
| `infrastructure-reactive` | `modulythe-reactive`        |

The servlet and reactive modules no longer impose starters, Spring Cloud nor Hibernate Validator: declare the starters
the application uses (see [Getting started](CONFIGURATION.md#getting-started)).

`modulythe-application` no longer brings Spring, and `modulythe-domain` no longer brings Hibernate Validator. Declare
what each module uses, e.g. `spring-context` (`@Service`, `@Component`), `spring-tx` (`@Transactional`),
`spring-security-core` (`@PreAuthorize`), `slf4j-api`, or `spring-boot-starter-validation` (Bean Validation).

Libraries tied to a Spring Boot generation follow it: Spring Cloud 2026.0 for Spring Boot 4.2,
`resilience4j-spring-boot4` instead of `resilience4j-spring-boot3`.

## 2. Configuration

- Remove `scanBasePackages`, `@ComponentScan` or `@Import` of `com.modulythe.framework` packages: the framework is
  auto-configured.
- Remove the workarounds of 0.0.1: placeholder `RestTemplate` beans, forced `micrometer-tracing` dependencies,
  exclusions of framework configurations.
- Remove the properties that no longer exist: `modulythe.exception.expose-details`, `modulythe.security.token-endpoint`,
  `modulythe.security.client.*`, `modulythe.rest.ssrf-protection`.
- `modulythe.security.mode`, `introspection-uri`, `client-id` and `client-secret` are unchanged;
  `modulythe.security.public-paths` and `modulythe.security.role-claims` are new.

## 3. Domain

- `BaseRootAggregate<T, ID>` becomes `BaseAggregateRoot<ID>`, built with `super(id)`. `restoreMetadata(long, Instant)`
  rehydrates a persisted aggregate and the new `inheritFrom(previous)` copies the version, the last modification date
  and the pending events when a builder copies an instance. `clearEvents()` is gone: publish `getDomainEvents()` after
  saving and go on with the persisted instance, which has none.
- `BaseEntity<T, ID>` becomes `BaseEntity<ID>`: the id may be any non-null type. Two entities are equal when they have the
  same concrete class and the same id.
- `BaseValueObject<T>` becomes `BaseValueObject`, without type parameter nor class argument; it keeps
  `attributesToIncludeInEqualityCheck()`. `Validate` is gone: check invariants in constructors or factories and throw a
  `BusinessException` of category `VALIDATION`.
- `BaseDomainEvent<T>` becomes `BaseDomainEvent`: no type parameter, builder nor event type; subclasses are plain
  immutable classes named in the past tense. `DomainEvent` is gone.
- Dates are `Instant`s instead of `LocalDateTime`s (`getLastModified()`, `getOccurredOn()`). `DomainClock.now()` gives
  the current time; tests fix it with `DomainClock.use(clock)` and `DomainClock.reset()`.
- `UniqueId` is backed by a `UUID`: `of(String)` requires a canonical UUID and throws a `VALIDATION` `BusinessException`
  (`UNIQUE_ID_EMPTY`, `UNIQUE_ID_INVALID_FORMAT`) instead of `InvalidUniqueIdFormatException`. Its message is in
  English: when ids come from URLs, map these codes to the not-found handling of the application. `of(UUID)` and
  `getUuid()` are new; the copy constructor and `@ValidUniqueId` are gone.
- `new BusinessException(message, code)` becomes `BusinessException.of(code, message)`: **the arguments are swapped**.
  `BusinessException.of(category, code, message)` sets the category, which gives the HTTP status. The nested
  `BusinessError` becomes the record `com.modulythe.framework.domain.exception.BusinessError` (`code()`, `message()`,
  `additionalInfo()`). `DomainConstraintViolationException` is replaced by the `VALIDATION` category.
- `Result`, `Notification` and `JsrValidatorProvider` are gone.
- `PageModel`, `PageableModel` and `SortModel` are records: accessors lose their `get` prefix (`items()`,
  `pageNumber()`, `itemsPerPage()`, `totalItems()`, `sort()`); `PageModel.builder(...)` becomes
  `PageModel.of(items, pageable, totalItems)`.

## 4. Queries

The `Filter*` classes (`FilterString`, `FilterDate`, `FilterNumber`, `FilterBoolean`, `FilterList`, `FilterRange`,
`FilterBuilder`, `FilterValues`...) are replaced by the `Filter` record and `FilterOperator`, and `PaginationFactory` by a
`QuerySchema` declared for each resource (see [Paginated and filtered queries](CONFIGURATION.md#paginated-and-filtered-queries)):

| 0.0.1                                                       | 1.0                                                  |
|-------------------------------------------------------------|------------------------------------------------------|
| `PaginationFactory.createPageable(page, size, column, dir)` | `schema.pageable(page, size, property, direction)`   |
| `PaginationFactory.createFilters(key, value, ...)`          | `schema.filter(field, operator, values...)`          |
| `FilterCriteriaBuilder` and its multi-field search          | `FilterCriteria.of(filters)` and `QuerySchema.search` |
| `ServletPageBuilder`                                        | `PageModel.of(items, pageable, totalItems)`          |

`FilterSpecificationBuilder` (JPA specifications) is gone.

## 5. Security

- The security configurations are auto-configured: remove the imports of `ServletSecurityConfig` or
  `ReactiveSecurityConfig`. To customize the chain beyond the properties, declare a `SecurityFilterChain` (or
  `SecurityWebFilterChain`): the framework one backs off.
- Roles get the `ROLE_` prefix and scopes the `SCOPE_` prefix: replace `hasAuthority('ADMIN')` with `hasRole('ADMIN')`.
- The principal is the `AuthenticatedUser` (`@AuthenticationPrincipal AuthenticatedUser user`) and the name of the
  authentication is the token subject. A token without `sub` is rejected: a custom converter calling
  `UserMapper.toAuthenticatedUser` turns its `IllegalArgumentException` into a `BadCredentialsException` to answer 401.
- `SecurityProperties` becomes the record `ModulytheSecurityProperties`, with the same `modulythe.security` prefix.
- The OAuth2 client helpers are gone (`ClientSecurityProperties`, `JwtAssertionService`, `TokenExchangePort`,
  `ReactiveTokenExchangePort`, `TokenResponse`, `SecurityAuditLogger`, `ClientCredentialsInterceptor` and the token
  exchange adapters): use Spring Security OAuth2 Client (see [Service to service](CONFIGURATION.md#service-to-service)).

## 6. Errors

- `ServletGlobalExceptionHandler` and `ReactiveGlobalExceptionHandler` become `ServletApiExceptionHandler` and
  `ReactiveApiExceptionHandler`, auto-configured. They only translate `BusinessException`s; unexpected exceptions become
  500 responses from Spring Boot, without technical details.
- These handlers only apply to `@RestController`s: a controller rendering HTML fragments (e.g. for HTMX) is a
  `@Controller` with `@ResponseBody`, so that its errors keep reaching the error handling of the application.
- The `ErrorResponse` body (`timestamp`, `status`, `error`, `message`, `path`) becomes a problem detail (`type`, `title`,
  `status`, `detail`, `instance`) whose `errors` list carries the business codes. Clients reading `message` read
  `detail`, and the business code is `errors[0].code`.
- `TechnicalException` and `MalFormedQueryException` are gone.

## 7. Moved classes

| 0.0.1                                                                   | 1.0                                                                      |
|-------------------------------------------------------------------------|--------------------------------------------------------------------------|
| `com.modulythe.framework.domain.ddd.BaseRootAggregate`                  | `com.modulythe.framework.domain.ddd.BaseAggregateRoot`                   |
| `com.modulythe.framework.domain.model.BusinessError`                    | `com.modulythe.framework.domain.exception.BusinessError`                 |
| `com.modulythe.framework.application.pagination.PaginationFactory`      | `com.modulythe.framework.application.query.QuerySchema`                  |
| `com.modulythe.framework.application.security.SecurityProperties`       | `com.modulythe.framework.infrastructure.security.ModulytheSecurityProperties` |
| `com.modulythe.framework.infrastructure.common.pagination.PageableMapper` | `com.modulythe.framework.infrastructure.persistence.PageableMapper`    |
| `com.modulythe.framework.infrastructure.common.security.SqlSanitizer`   | `com.modulythe.framework.infrastructure.persistence.SqlSanitizer`        |
| `com.modulythe.framework.infrastructure.common.AbstractR2dbcConverter`  | `com.modulythe.framework.reactive.r2dbc.AbstractR2dbcConverter`          |
| `com.modulythe.framework.infrastructure.common.pagination.ReactivePageBuilder` | `com.modulythe.framework.reactive.r2dbc.ReactivePageBuilder`      |
| `com.modulythe.framework.infrastructure.common.pagination.FilterCriteriaBuilder` | `com.modulythe.framework.reactive.r2dbc.FilterCriteria`         |
| `com.modulythe.framework.infrastructure.rest.ReactiveTechnicalRestClient` | `com.modulythe.framework.reactive.rest.ReactiveTechnicalRestClient`    |

`AbstractR2dbcConverter` keeps its constructor and its `getWritingGenericConverter()` and `getReadingGenericConverter()`
methods; `getWritingConverter()` and `getReadingConverter()` are gone. `ReactiveTechnicalRestClient` accepts a `null`
token and a `null` body, and adds `exchange(...)` for generic response types.

## 8. Removed without replacement

Declare these small helpers in the application when it still needs them:

- `EntityMapperUtils`, `JpaMapper` and `AbstractAttributeConverter`;
- `ServletTechnicalRestClient`: use Spring's `RestClient`;
- `UrlValidator`;
- `ModulytheReactiveConfig` and the `@RefreshScope` support.
