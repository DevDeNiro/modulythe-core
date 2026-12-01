# Configuration Reference

Ce document décrit l'intégration de Modulythe dans une application Spring Boot et ses propriétés.

## Table des matières

- [Intégration](#intégration)
- [Sécurité - Resource Server](#sécurité---resource-server)
- [Gestion des erreurs](#gestion-des-erreurs)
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
requêtes par bearer token. La sécurité des méthodes (`@PreAuthorize`) est toujours activée.

| Propriété                              | Type     | Défaut | Description                                                    |
|----------------------------------------|----------|--------|----------------------------------------------------------------|
| `modulythe.security.mode`              | `String` | `jwt`  | Validation des tokens : `jwt` ou `opaque`                      |
| `modulythe.security.introspection-uri` | `String` | -      | URI d'introspection du token (requis si mode = `opaque`)       |
| `modulythe.security.client-id`         | `String` | -      | Client ID pour l'introspection (requis si mode = `opaque`)     |
| `modulythe.security.client-secret`     | `String` | -      | Client Secret pour l'introspection (requis si mode = `opaque`) |

Une configuration `opaque` incomplète fait échouer le démarrage avec un message explicite.

### Exemple - Mode JWT (défaut)

```yaml
spring:
    security:
        oauth2:
            resourceserver:
                jwt:
                    issuer-uri: https://auth.example.com/realms/my-realm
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
