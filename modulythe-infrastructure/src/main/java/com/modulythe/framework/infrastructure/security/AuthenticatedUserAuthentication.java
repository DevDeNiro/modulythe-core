package com.modulythe.framework.infrastructure.security;

import com.modulythe.framework.application.security.AuthenticatedUser;
import com.modulythe.framework.application.security.UserMapper;
import org.apache.commons.lang3.StringUtils;
import org.jspecify.annotations.Nullable;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.io.Serial;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * The authentication of a validated bearer token, for the servlet and reactive stacks. Its principal is the
 * {@link AuthenticatedUser} mapped from the token claims, e.g. {@code @AuthenticationPrincipal AuthenticatedUser user},
 * and its name is the token subject.
 */
public final class AuthenticatedUserAuthentication extends AbstractAuthenticationToken {

    @Serial
    private static final long serialVersionUID = 1L;

    private final AuthenticatedUser user;

    @SuppressWarnings("serial") // the Jwt or the introspected principal, both serializable
    private final Object credentials;

    private AuthenticatedUserAuthentication(AuthenticatedUser user, Object credentials,
                                            Collection<? extends GrantedAuthority> authorities) {
        super(authorities);
        this.user = user;
        this.credentials = credentials;
        setAuthenticated(true);
    }

    /**
     * The authorities are the user roles prefixed with {@code ROLE_}, for {@code hasRole('ADMIN')}, and the token
     * scopes ({@code scope} or {@code scp}) prefixed with {@code SCOPE_}, for {@code hasAuthority('SCOPE_orders:read')}.
     *
     * @param credentials the validated token: the {@code Jwt} or the introspected principal
     * @throws BadCredentialsException if the claims do not identify a user
     */
    public static AuthenticatedUserAuthentication of(UserMapper userMapper, Map<String, Object> claims,
                                                     Object credentials) {
        AuthenticatedUser user;
        try {
            user = userMapper.toAuthenticatedUser(claims);
        } catch (IllegalArgumentException e) {
            throw new BadCredentialsException(e.getMessage(), e);
        }
        Stream<String> roles = user.roles().stream().map(role -> "ROLE_" + role);
        Stream<String> scopes = Stream.of(claims.get("scope"), claims.get("scp"))
                .flatMap(AuthenticatedUserAuthentication::scopes)
                .map(scope -> "SCOPE_" + scope);
        List<GrantedAuthority> authorities = Stream.concat(roles, scopes)
                .distinct()
                .<GrantedAuthority>map(SimpleGrantedAuthority::new)
                .toList();
        return new AuthenticatedUserAuthentication(user, credentials, authorities);
    }

    private static Stream<String> scopes(@Nullable Object claim) {
        return switch (claim) {
            case String scopes -> Arrays.stream(StringUtils.split(scopes));
            case Collection<?> scopes -> scopes.stream().map(String::valueOf);
            case null, default -> Stream.empty();
        };
    }

    @Override
    public AuthenticatedUser getPrincipal() {
        return user;
    }

    @Override
    public Object getCredentials() {
        return credentials;
    }

    /**
     * Returns the token subject.
     */
    @Override
    public String getName() {
        return user.uuid();
    }
}
