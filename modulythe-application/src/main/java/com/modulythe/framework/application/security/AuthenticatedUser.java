package com.modulythe.framework.application.security;

import java.io.Serializable;
import java.util.List;
import java.util.Objects;

/**
 * The user authenticated by a bearer token (JWT or opaque).
 *
 * @param uuid      the token subject
 * @param firstName the given name, empty when the token has none
 * @param lastName  the family name, empty when the token has none
 * @param email     the email, empty when the token has none
 * @param roles     the roles granted by the token
 */
public record AuthenticatedUser(String uuid, String firstName, String lastName, String email, List<String> roles)
        implements Serializable {

    public AuthenticatedUser {
        Objects.requireNonNull(uuid, "uuid must not be null");
        Objects.requireNonNull(firstName, "firstName must not be null");
        Objects.requireNonNull(lastName, "lastName must not be null");
        Objects.requireNonNull(email, "email must not be null");
        roles = List.copyOf(roles);
    }
}
