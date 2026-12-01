# Configuration Reference

Ce document décrit l'intégration de Modulythe dans une application Spring Boot et ses propriétés.

## Table des matières

- [Intégration](#intégration)
- [Sécurité - Resource Server](#sécurité---resource-server)
- [Gestion des erreurs](#gestion-des-erreurs)
- [Requêtes paginées et filtrées](#requêtes-paginées-et-filtrées)
- [Client REST](#client-rest)
- [Logs](#logs)

---

## Intégration

`modulythe-servlet` et `modulythe-reactive` s'activent par auto-configuration : aucun `scanBasePackages` n'est
nécessaire. Ils n'imposent aucun starter ; chaque fonctionnalité s'active selon ce que l'application embarque :

| Fonctionnalité                       | Dépendances de l'application                                                                  |
|--------------------------------------|-----------------------------------------------------------------------------------------------|
| Erreurs des `@RestController`        | `spring-boot-starter-webmvc` ou `spring-boot-starter-webflux`                                 |
| Resource server (JWT ou opaque)      | `spring-boot-starter-security` et `spring-boot-starter-security-oauth2-resource-server`       |
| `ReactiveTechnicalRestClient`        | un `WebClient.Builder`, fourni par `spring-boot-starter-webclient`                            |

Chaque bean du framework se retire dès que l'application déclare le sien : `SecurityFilterChain` ou
`SecurityWebFilterChain`, `ResponseEntityExceptionHandler`, `UserMapper`, `ReactiveTechnicalRestClient`.

---

## Sécurité - Resource Server

Sans `SecurityFilterChain` (ou `SecurityWebFilterChain`) déclarée par l'application, Modulythe sécurise toutes les
requêtes hors chemins publics par bearer token, sans session ni CSRF. Les refus sont des *problem details* sans détail
technique : 401 avec l'en-tête `WWW-Authenticate: Bearer`, 403 sinon. La sécurité des méthodes (`@PreAuthorize`) est
toujours activée.

| Propriété                              | Type           | Défaut                          | Description                                                    |
|----------------------------------------|----------------|---------------------------------|----------------------------------------------------------------|
| `modulythe.security.mode`              | `String`       | `jwt`                           | Validation des tokens : `jwt` ou `opaque`                      |
| `modulythe.security.introspection-uri` | `String`       | -                               | URI d'introspection du token (requis si mode = `opaque`)       |
| `modulythe.security.client-id`         | `String`       | -                               | Client ID pour l'introspection (requis si mode = `opaque`)     |
| `modulythe.security.client-secret`     | `String`       | -                               | Client Secret pour l'introspection (requis si mode = `opaque`) |
| `modulythe.security.public-paths`      | `List<String>` | `/actuator/health/**`, `/error` | Chemins accessibles sans token                                 |
| `modulythe.security.role-claims`       | `List<String>` | `roles`, `realm_access.roles`   | Claims portant les rôles ; un point descend dans un objet      |

Une configuration `opaque` incomplète fait échouer le démarrage avec un message explicite. Renseigner `public-paths`
remplace la valeur par défaut : y reprendre les sondes de santé si besoin.

### Utilisateur et autorisations

Le principal est un `AuthenticatedUser` (sujet du token dans `uuid`, prénom, nom, email et rôles) ; le nom de
l'authentification (`Principal#getName()`) est le sujet du token. Un token sans `sub` est refusé (401).

```java
@GetMapping("/me")
Profile me(@AuthenticationPrincipal AuthenticatedUser user) { ... }
```

Les autorités sont les rôles préfixés par `ROLE_` et les scopes du token (`scope` ou `scp`) préfixés par `SCOPE_` :

```java
@PreAuthorize("hasRole('ADMIN') or hasAuthority('SCOPE_orders:write')")
```

Pour un autre mapping des claims, déclarer son propre bean `UserMapper`.

### Audience et CORS

L'audience des JWT se valide avec la propriété Spring Boot `spring.security.oauth2.resourceserver.jwt.audiences`.

Pour le CORS, déclarer un bean `UrlBasedCorsConfigurationSource` nommé `corsConfigurationSource` : Spring Security
l'applique à la chaîne par défaut. En WebFlux, utiliser `org.springframework.web.cors.reactive.UrlBasedCorsConfigurationSource`.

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

### Exemple - Mode JWT (défaut)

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

### Exemple - Mode Opaque Token

```yaml
modulythe:
    security:
        mode: opaque
        introspection-uri: https://auth.example.com/oauth/introspect
        client-id: my-service
        client-secret: ${INTROSPECTION_SECRET}
```

Les secrets doivent venir de variables d'environnement, jamais d'un fichier versionné.

---

## Gestion des erreurs

Les erreurs des `@RestController` sont rendues en *problem details* (RFC 9457, `application/problem+json`) :

- les erreurs Spring (paramètre manquant, JSON invalide, ressource introuvable...) gardent leur statut ;
- une `BusinessException` prend le statut de sa catégorie : `BUSINESS_RULE` → 422, `VALIDATION` → 400,
  `NOT_FOUND` → 404, `CONFLICT` → 409, `FORBIDDEN` → 403 ;
- les autres exceptions, dont celles de Spring Security, sont laissées à Spring Boot et Spring Security (401, 403,
  500 sans détail technique).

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

Les contrôleurs de vues ne sont pas concernés. Pour rendre une page ou un fragment HTML, une application peut réutiliser
`ProblemDetails.statusOf(category)` et `ProblemDetails.of(exception)`.

---

## Requêtes paginées et filtrées

Un `QuerySchema` (module `modulythe-application`) déclare ce qu'un client peut demander sur une ressource : champs
filtrables avec leur type et leurs opérateurs, recherches textuelles, propriétés triables et taille de page maximale
(100 par défaut). Tout le reste est refusé, si bien qu'une requête ne peut ni filtrer ni trier sur une propriété non
exposée.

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

- Les pages sont numérotées à partir de 1.
- `CONTAINS` est un `LIKE` insensible à la casse dont les jokers saisis (`%`, `_`) sont échappés ; une recherche
  (`search`) correspond si l'une de ses propriétés correspond.
- `GREATER_THAN` et `LESS_THAN` sont stricts, `BETWEEN` inclut ses bornes.
- Une requête invalide lève une `BusinessException` de catégorie `VALIDATION` (400) : `PAGE_SIZE_TOO_LARGE`,
  `SORT_NOT_ALLOWED`, `FILTER_NOT_ALLOWED`, `FILTER_VALUE_INVALID` (valeur non conforme au type) ou `FILTER_INVALID`
  (nombre de valeurs, bornes inversées).

Côté persistance, `PageableMapper.toSpringPageable(pageable)` produit le `Pageable` de Spring Data. En R2DBC,
`FilterCriteria.of(filters)` produit les `Criteria` (filtres combinés par ET) et `ReactivePageBuilder.buildPage(...)`
assemble la page :

```java
Query query = Query.query(FilterCriteria.of(filters));
return ReactivePageBuilder.buildPage(
        template.select(query.with(PageableMapper.toSpringPageable(pageable)), Order.class),
        template.count(query, Order.class),
        pageable);
```

---

## Client REST

`ReactiveTechnicalRestClient` appelle des API REST avec le `WebClient.Builder` de l'application :
`getData`, `postData`, `putData`, `deleteData`, ou `exchange` pour toute méthode et un type de réponse générique
(`ParameterizedTypeReference`). Le token est optionnel : sans token, aucun en-tête `Authorization` n'est envoyé. Une
réponse en erreur est journalisée en WARN (statut, méthode, URL sans query string) puis propagée en
`WebClientResponseException`.

Pour les appels de service à service, préférer un `WebClient` configuré avec le support OAuth2 Client de Spring
Security.

---

## Logs

Le fichier `modulythe/logging/logback-defaults.xml` (module `modulythe-infrastructure`) fournit deux appenders, à
inclure depuis le `logback-spring.xml` de l'application (voir l'en-tête du fichier).

| Propriété                    | Type     | Défaut                  | Description                                                          |
|------------------------------|----------|-------------------------|----------------------------------------------------------------------|
| `modulythe.logging.appender` | `String` | `MODULYTHE_STDOUT_TEXT` | Appender racine : `MODULYTHE_STDOUT_TEXT` ou `MODULYTHE_STDOUT_JSON` |

L'appender JSON nécessite la dépendance `net.logstash.logback:logstash-logback-encoder` dans l'application.

```yaml
modulythe:
    logging:
        appender: MODULYTHE_STDOUT_JSON
```
