# Configuration Reference

Ce document décrit les propriétés de configuration de Modulythe.

## Table des matières

- [Sécurité - Resource Server](#sécurité---resource-server)
- [Gestion des erreurs](#gestion-des-erreurs)
- [Logs](#logs)

---

## Sécurité - Resource Server

Configuration de l'authentification entrante de votre API (Resource Server).

| Propriété                              | Type     | Défaut | Description                                                    |
|----------------------------------------|----------|--------|----------------------------------------------------------------|
| `modulythe.security.mode`              | `String` | `jwt`  | Mode d'authentification : `jwt` ou `opaque`                    |
| `modulythe.security.introspection-uri` | `String` | -      | URI d'introspection du token (requis si mode = `opaque`)       |
| `modulythe.security.client-id`         | `String` | -      | Client ID pour l'introspection (requis si mode = `opaque`)     |
| `modulythe.security.client-secret`     | `String` | -      | Client Secret pour l'introspection (requis si mode = `opaque`) |

### Exemple - Mode JWT (défaut)

```yaml
modulythe:
    security:
        mode: jwt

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

| Propriété                            | Type      | Défaut  | Description                                        |
|--------------------------------------|-----------|---------|----------------------------------------------------|
| `modulythe.exception.expose-details` | `boolean` | `false` | Expose les messages d'erreur détaillés aux clients |

- **`false` (production)** : les messages d'erreur sont remplacés par un message générique avec un ID de référence.
  L'erreur complète est loggée côté serveur.
- **`true` (développement)** : les messages d'erreur bruts sont renvoyés au client.

### Format de réponse d'erreur

```json
{
  "timestamp": "2024-01-25T10:30:00",
  "status": 500,
  "error": "Unexpected Error",
  "message": "An unexpected error occurred. Please contact support with reference ID: A1B2C3D4",
  "path": "/api/users"
}
```

---

## Logs

Le fichier `modulythe/logging/logback-defaults.xml` (module `modulythe-infrastructure`) fournit deux appenders, à
inclure depuis le `logback-spring.xml` de l'application (voir l'en-tête du fichier).

| Propriété                    | Type     | Défaut                  | Description                                                 |
|------------------------------|----------|-------------------------|-------------------------------------------------------------|
| `modulythe.logging.appender` | `String` | `MODULYTHE_STDOUT_TEXT` | Appender racine : `MODULYTHE_STDOUT_TEXT` ou `MODULYTHE_STDOUT_JSON` |

L'appender JSON nécessite la dépendance `net.logstash.logback:logstash-logback-encoder` dans l'application.

```yaml
modulythe:
    logging:
        appender: MODULYTHE_STDOUT_JSON
```
