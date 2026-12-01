package com.modulythe.framework.infrastructure.security;

import com.modulythe.framework.application.security.AuthenticatedUser;
import com.modulythe.framework.application.security.UserMapper;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.List;
import java.util.Map;

/**
 * Builds the authentication of a validated token, for the servlet and reactive stacks.
 */
public final class AuthenticatedUserAuthentication {

    private AuthenticatedUserAuthentication() {
    }

    /**
     * The principal is the {@link AuthenticatedUser} mapped from the token claims; the authorities are its roles.
     */
    public static AbstractAuthenticationToken of(UserMapper userMapper, Map<String, Object> claims, Object credentials) {
        AuthenticatedUser user = userMapper.toAuthenticatedUser(claims);
        List<SimpleGrantedAuthority> authorities = user.roles().stream().map(SimpleGrantedAuthority::new).toList();
        return new UsernamePasswordAuthenticationToken(user, credentials, authorities);
    }
}
