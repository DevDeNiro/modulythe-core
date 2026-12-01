package com.modulythe.framework.infrastructure.security;

import com.modulythe.framework.application.security.UserMapper;
import org.apache.commons.lang3.StringUtils;
import org.jspecify.annotations.Nullable;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.util.List;

/**
 * Resource server settings, bound to {@code modulythe.security.*}.
 *
 * @param mode             how bearer tokens are validated: {@code jwt} (default) or {@code opaque}
 * @param introspectionUri token introspection endpoint, required in opaque mode
 * @param clientId         client id used for introspection, required in opaque mode
 * @param clientSecret     client secret used for introspection, required in opaque mode
 * @param publicPaths      path patterns reachable without token, by default the health probes and {@code /error}
 * @param roleClaims       claims holding the user roles, by default {@link UserMapper#DEFAULT_ROLE_CLAIMS}
 */
@ConfigurationProperties("modulythe.security")
public record ModulytheSecurityProperties(
        @DefaultValue("jwt") Mode mode,
        @Nullable String introspectionUri,
        @Nullable String clientId,
        @Nullable String clientSecret,
        @DefaultValue({"/actuator/health/**", "/error"}) List<String> publicPaths,
        @DefaultValue List<String> roleClaims) {

    /**
     * @throws IllegalArgumentException if the opaque mode misses an introspection setting
     */
    public ModulytheSecurityProperties {
        if (mode == Mode.OPAQUE && StringUtils.isAnyBlank(introspectionUri, clientId, clientSecret)) {
            throw new IllegalArgumentException(
                    "modulythe.security.introspection-uri, client-id and client-secret are required in opaque mode");
        }
        publicPaths = List.copyOf(publicPaths);
        roleClaims = roleClaims.isEmpty() ? UserMapper.DEFAULT_ROLE_CLAIMS : List.copyOf(roleClaims);
    }

    public enum Mode {
        JWT,
        OPAQUE
    }
}
