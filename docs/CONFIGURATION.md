# Modulythe Reference

How to integrate Modulythe into a Spring Boot 4 application, and what it configures.

## Contents

- [Getting started](#getting-started)
- [Security: resource server](#security-resource-server)
- [Error handling](#error-handling)
- [Paginated and filtered queries](#paginated-and-filtered-queries)
- [R2DBC](#r2dbc)
- [Outbound calls](#outbound-calls)
- [Logging](#logging)

---

## Getting started

Every module shares the same version. Depend on the module matching each layer of the application:

| Module                    | For                     | Provides                                                                     |
|---------------------------|-------------------------|------------------------------------------------------------------------------|
| `modulythe-domain`        | the domain              | DDD building blocks, business errors and pagination models                   |
| `modulythe-application`   | the application layer   | query schemas, authenticated user and token claims mapping                   |
| `modulythe-servlet`       | a Spring MVC adapter    | resource server and problem details, auto-configured                         |
| `modulythe-reactive`      | a WebFlux adapter       | resource server and problem details, auto-configured; R2DBC and REST helpers |

`modulythe-domain` only depends on Apache Commons Lang and JSpecify. `modulythe-servlet` and `modulythe-reactive` bring
`modulythe-infrastructure`, `modulythe-application` and `modulythe-domain`.

```xml
<dependency>
    <groupId>com.modulythe.framework</groupId>
    <artifactId>modulythe-reactive</artifactId>
    <version>${modulythe.version}</version>
</dependency>
```

```kotlin
implementation("com.modulythe.framework:modulythe-reactive:$modulytheVersion")
```

The servlet and reactive modules are auto-configured: no component scan is needed. They impose no starter; each feature
turns on with the dependencies of the application:

| Feature                            | Application dependencies                                       |
|------------------------------------|----------------------------------------------------------------|
| Problem details for controllers    | `spring-boot-starter-webmvc` or `spring-boot-starter-webflux`  |
| Resource server (JWT or opaque)    | `spring-boot-starter-security-oauth2-resource-server`          |
| `ReactiveTechnicalRestClient`      | a `WebClient.Builder`, provided by `spring-boot-starter-webclient` |

With these dependencies, the minimal configuration of a JWT resource server is the issuer of the tokens:

```yaml
spring:
    security:
        oauth2:
            resourceserver:
                jwt:
                    issuer-uri: https://auth.example.com/realms/my-realm
```

Each framework bean backs off when the application declares its own: `SecurityFilterChain` or `SecurityWebFilterChain`,
`ResponseEntityExceptionHandler`, `UserMapper`, `ReactiveTechnicalRestClient`.

---

## Security: resource server

Unless the application declares a `SecurityFilterChain` (or a `SecurityWebFilterChain`), Modulythe secures every request
but the public paths with bearer tokens, without session nor CSRF. Rejections are problem details without technical
details: 401 with a `WWW-Authenticate: Bearer` header, or 403. Method security (`@PreAuthorize`) is always enabled.

| Property                               | Type           | Default                         | Description                                                   |
|----------------------------------------|----------------|---------------------------------|---------------------------------------------------------------|
| `modulythe.security.mode`              | `String`       | `jwt`                           | How tokens are validated: `jwt` or `opaque`                   |
| `modulythe.security.introspection-uri` | `String`       | -                               | Token introspection endpoint, required in `opaque` mode       |
| `modulythe.security.client-id`         | `String`       | -                               | Client id used for introspection, required in `opaque` mode   |
| `modulythe.security.client-secret`     | `String`       | -                               | Client secret used for introspection, required in `opaque` mode |
| `modulythe.security.public-paths`      | `List<String>` | `/actuator/health/**`, `/error` | Path patterns reachable without token                         |
| `modulythe.security.role-claims`       | `List<String>` | `roles`, `realm_access.roles`   | Claims holding the roles; a dot walks into a nested object    |

An incomplete `opaque` configuration fails the startup with an explicit message. Setting `public-paths` replaces the
default value: keep the health probes in it when needed.

### User and authorities

The principal is an `AuthenticatedUser`: the token subject (`uuid`), first name, last name, email and roles. The name of
the authentication, `Principal#getName()`, is the token subject. A token without `sub` is rejected (401).

```java
@GetMapping("/me")
Profile me(@AuthenticationPrincipal AuthenticatedUser user) { ... }
```

The authorities are the roles prefixed with `ROLE_` and the token scopes (`scope` or `scp`) prefixed with `SCOPE_`:

```java
@PreAuthorize("hasRole('ADMIN') or hasAuthority('SCOPE_orders:write')")
```

To map the claims differently, declare a `UserMapper` bean.

### Audience and CORS

The audience of JWTs is validated with the Spring Boot property `spring.security.oauth2.resourceserver.jwt.audiences`.

For CORS, declare a `UrlBasedCorsConfigurationSource` bean named `corsConfigurationSource`: Spring Security applies it to
the default chain. With WebFlux, use `org.springframework.web.cors.reactive.UrlBasedCorsConfigurationSource`.

```java
@Bean
UrlBasedCorsConfigurationSource corsConfigurationSource() {
    CorsConfiguration cors = new CorsConfiguration();
    cors.setAllowedOrigins(List.of("https://app.example.com"));
    cors.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE"));
    cors.setAllowedHeaders(List.of("Authorization", "Content-Type"));
    UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
    source.registerCorsConfiguration("/**", cors);
    return source;
}
```

### Example: JWT (default)

```yaml
spring:
    security:
        oauth2:
            resourceserver:
                jwt:
                    issuer-uri: https://auth.example.com/realms/my-realm
                    audiences: my-api
modulythe:
    security:
        public-paths: /actuator/health/**, /api/public/**
        role-claims: realm_access.roles, resource_access.my-api.roles
```

### Example: opaque token

```yaml
modulythe:
    security:
        mode: opaque
        introspection-uri: https://auth.example.com/oauth/introspect
        client-id: my-service
        client-secret: ${INTROSPECTION_SECRET}
```

Secrets come from environment variables, never from a versioned file.

---

## Error handling

The errors of `@RestController`s are rendered as problem details (RFC 9457, `application/problem+json`):

- Spring errors (missing parameter, unreadable body, unknown resource...) keep their status;
- a `BusinessException` gets the status of its category: `BUSINESS_RULE` → 422, `VALIDATION` → 400, `NOT_FOUND` → 404,
  `CONFLICT` → 409, `FORBIDDEN` → 403;
- other exceptions, including Spring Security ones, are left to Spring Boot and Spring Security (401, 403, or 500
  without technical details).

```json
{
  "type": "about:blank",
  "title": "Conflict",
  "status": 409,
  "detail": "Order already shipped",
  "instance": "/api/orders/42",
  "errors": [
    { "code": "ORDER_SHIPPED", "message": "Order already shipped", "additionalInfo": {} }
  ]
}
```

View controllers are not concerned. To render a page or an HTML fragment, reuse `ProblemDetails.statusOf(category)` and
`ProblemDetails.of(exception)`.

---

## Paginated and filtered queries

A `QuerySchema` (module `modulythe-application`) declares what a client may request on a resource: the filterable fields
with their type and operators, the text searches, the sortable properties and the maximum page size (100 by default).
Everything else is rejected, so a request can neither filter nor sort on a property that is not exposed.

```java
private static final QuerySchema ORDERS = QuerySchema.builder()
        .filter("status", FieldType.enumOf(OrderStatus.class), FilterOperator.EQUALS, FilterOperator.IN)
        .filter("createdAt", FieldType.INSTANT, FilterOperator.GREATER_THAN, FilterOperator.LESS_THAN)
        .search("q", "reference", "customerName")
        .sortable("createdAt", "reference")
        .maxPageSize(50)
        .build();

PageableModel pageable = ORDERS.pageable(page, size, "createdAt", SortModel.Direction.DESC);
List<Filter> filters = List.of(
        ORDERS.filter("status", FilterOperator.IN, "OPEN", "SHIPPED"),
        ORDERS.filter("q", FilterOperator.CONTAINS, searchText));
```

- Pages are numbered from 1.
- `CONTAINS` is a case-insensitive `LIKE` whose typed wildcards (`%`, `_`) are escaped; a search matches when any of its
  properties matches.
- `GREATER_THAN` and `LESS_THAN` are strict, `BETWEEN` includes its bounds.
- An invalid request throws a `BusinessException` of category `VALIDATION` (400): `PAGE_SIZE_TOO_LARGE`,
  `SORT_NOT_ALLOWED`, `FILTER_NOT_ALLOWED`, `FILTER_VALUE_INVALID` (value not matching the type) or `FILTER_INVALID`
  (number of values, reversed bounds).

`PageableMapper.toSpringPageable(pageable)` gives the matching Spring Data `Pageable`.

---

## R2DBC

`FilterCriteria.of(filters)` translates the filters into Spring Data Relational `Criteria`, combined with AND, and
`ReactivePageBuilder.buildPage(...)` assembles the page:

```java
Query query = Query.query(FilterCriteria.of(filters));
return ReactivePageBuilder.buildPage(
        template.select(query.with(PageableMapper.toSpringPageable(pageable)), Order.class),
        template.count(query, Order.class),
        pageable);
```

`AbstractR2dbcConverter` maps a closed set of values, typically an enum, to column values and back. Register the
converters in the `R2dbcCustomConversions` of the application:

```java
class OrderStatusConverter extends AbstractR2dbcConverter<OrderStatus, String> {
    OrderStatusConverter() {
        super(OrderStatus::code, OrderStatus.values());
    }
}

@Bean
R2dbcCustomConversions r2dbcCustomConversions(List<AbstractR2dbcConverter<?, ?>> converters) {
    List<Object> genericConverters = new ArrayList<>();
    converters.forEach(converter -> {
        genericConverters.add(converter.getWritingGenericConverter());
        genericConverters.add(converter.getReadingGenericConverter());
    });
    return R2dbcCustomConversions.of(PostgresDialect.INSTANCE, genericConverters);
}
```

The converters also apply to the filter values, e.g. `status IN (...)`.

---

## Outbound calls

### Relaying a token

`ReactiveTechnicalRestClient` calls REST APIs with the `WebClient.Builder` of the application: `getData`, `postData`,
`putData`, `deleteData`, or `exchange` for any method and a generic response type (`ParameterizedTypeReference`). The
token is optional: without token, no `Authorization` header is sent. An error response is logged at WARN level (status,
method and URL without query string), then propagated as a `WebClientResponseException`.

### Service to service

Service-to-service calls rely on Spring Security OAuth2 Client (`spring-boot-starter-security-oauth2-client`): it fetches,
caches and renews the access token. With the `client_credentials` grant and a `private_key_jwt` client authentication:

```yaml
spring:
    security:
        oauth2:
            client:
                registration:
                    billing:
                        provider: keycloak
                        client-id: my-service
                        authorization-grant-type: client_credentials
                        client-authentication-method: private_key_jwt
                provider:
                    keycloak:
                        issuer-uri: https://auth.example.com/realms/my-realm
```

```java
@Bean
ReactiveOAuth2AuthorizedClientManager authorizedClientManager(ReactiveClientRegistrationRepository registrations,
        ReactiveOAuth2AuthorizedClientService authorizedClients, JWK signingKey) {
    WebClientReactiveClientCredentialsTokenResponseClient tokenClient =
            new WebClientReactiveClientCredentialsTokenResponseClient();
    tokenClient.addParametersConverter(new NimbusJwtClientAuthenticationParametersConverter<>(registration -> signingKey));
    AuthorizedClientServiceReactiveOAuth2AuthorizedClientManager manager =
            new AuthorizedClientServiceReactiveOAuth2AuthorizedClientManager(registrations, authorizedClients);
    manager.setAuthorizedClientProvider(ReactiveOAuth2AuthorizedClientProviderBuilder.builder()
            .clientCredentials(clientCredentials -> clientCredentials.accessTokenResponseClient(tokenClient))
            .build());
    return manager;
}

@Bean
WebClient billingClient(WebClient.Builder builder, ReactiveOAuth2AuthorizedClientManager authorizedClientManager) {
    ServerOAuth2AuthorizedClientExchangeFilterFunction oauth2 =
            new ServerOAuth2AuthorizedClientExchangeFilterFunction(authorizedClientManager);
    oauth2.setDefaultClientRegistrationId("billing");
    return builder.filter(oauth2).build();
}
```

`signingKey` is the private key of the service, as a Nimbus `JWK` whose public part is registered at the authorization
server. With Spring MVC, the equivalents are `OAuth2AuthorizedClientManager` and `OAuth2ClientHttpRequestInterceptor` for
`RestClient`.

---

## Logging

The `modulythe/logging/logback-defaults.xml` file (module `modulythe-infrastructure`) provides two appenders, to include
from the `logback-spring.xml` of the application (see the header of the file).

| Property                     | Type     | Default                 | Description                                                      |
|------------------------------|----------|-------------------------|------------------------------------------------------------------|
| `modulythe.logging.appender` | `String` | `MODULYTHE_STDOUT_TEXT` | Root appender: `MODULYTHE_STDOUT_TEXT` or `MODULYTHE_STDOUT_JSON` |

The JSON appender needs the `net.logstash.logback:logstash-logback-encoder` dependency in the application.

```yaml
modulythe:
    logging:
        appender: MODULYTHE_STDOUT_JSON
```
