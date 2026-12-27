package com.modulythe.framework.application.security;

import org.apache.commons.lang3.StringUtils;
import org.jspecify.annotations.Nullable;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Stream;

/**
 * Maps the claims of a validated token (JWT or introspection result) to an {@link AuthenticatedUser}.
 * <p>
 * The roles are the union of the role claims. A dot walks into nested objects, e.g. {@code realm_access.roles} for
 * Keycloak realm roles or {@code resource_access.my-api.roles} for the roles of a Keycloak client.
 */
public class UserMapper {

    /**
     * {@code roles}, then Keycloak realm roles.
     */
    public static final List<String> DEFAULT_ROLE_CLAIMS = List.of("roles", "realm_access.roles");

    private final List<String> roleClaims;

    public UserMapper() {
        this(DEFAULT_ROLE_CLAIMS);
    }

    public UserMapper(List<String> roleClaims) {
        this.roleClaims = List.copyOf(roleClaims);
    }

    /**
     * @throws IllegalArgumentException if the claims have no subject
     */
    public AuthenticatedUser toAuthenticatedUser(Map<String, Object> claims) {
        String subject = text(claims, "sub");
        if (StringUtils.isBlank(subject)) {
            throw new IllegalArgumentException("The token has no subject");
        }
        return new AuthenticatedUser(subject, text(claims, "given_name"), text(claims, "family_name"),
                text(claims, "email"), roles(claims));
    }

    private List<String> roles(Map<String, Object> claims) {
        return roleClaims.stream()
                .map(path -> resolve(claims, path))
                .<Object>flatMap(value -> value instanceof Collection<?> roles ? roles.stream() : Stream.empty())
                .filter(Objects::nonNull)
                .map(Object::toString)
                .distinct()
                .toList();
    }

    private static @Nullable Object resolve(Map<String, Object> claims, String path) {
        Object value = claims;
        for (String name : StringUtils.split(path, '.')) {
            if (!(value instanceof Map<?, ?> object)) {
                return null;
            }
            value = object.get(name);
        }
        return value;
    }

    private static String text(Map<String, Object> claims, String claim) {
        return claims.get(claim) instanceof String value ? value : "";
    }
}
