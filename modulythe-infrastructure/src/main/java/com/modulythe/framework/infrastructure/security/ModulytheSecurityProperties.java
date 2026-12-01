package com.modulythe.framework.infrastructure.security;

import org.apache.commons.lang3.StringUtils;
import org.jspecify.annotations.Nullable;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Resource server settings, bound to {@code modulythe.security.*}.
 *
 * @param mode             how bearer tokens are validated: {@code jwt} (default) or {@code opaque}
 * @param introspectionUri token introspection endpoint, required in opaque mode
 * @param clientId         client id used for introspection, required in opaque mode
 * @param clientSecret     client secret used for introspection, required in opaque mode
 */
@ConfigurationProperties("modulythe.security")
public record ModulytheSecurityProperties(
        @DefaultValue("jwt") Mode mode,
        @Nullable String introspectionUri,
        @Nullable String clientId,
        @Nullable String clientSecret) {

    /**
     * @throws IllegalArgumentException if the opaque mode misses an introspection setting
     */
    public ModulytheSecurityProperties {
        if (mode == Mode.OPAQUE && StringUtils.isAnyBlank(introspectionUri, clientId, clientSecret)) {
            throw new IllegalArgumentException(
                    "modulythe.security.introspection-uri, client-id and client-secret are required in opaque mode");
        }
    }

    public enum Mode {
        JWT,
        OPAQUE
    }
}
