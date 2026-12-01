package com.modulythe.framework.servlet.autoconfigure;

import com.modulythe.framework.application.security.UserMapper;
import com.modulythe.framework.infrastructure.security.AuthenticatedUserAuthentication;
import com.modulythe.framework.infrastructure.security.ModulytheSecurityProperties;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy;

/**
 * OAuth2 resource server security for Spring MVC applications.
 * <p>
 * Binds {@link ModulytheSecurityProperties}, exposes a {@link UserMapper}, enables method security and, unless the
 * application defines its own {@link SecurityFilterChain}, secures every request with bearer tokens (JWT or opaque).
 * Runs before Spring Boot's security auto-configuration, whose default chain then backs off.
 */
@AutoConfiguration(beforeName = {
        "org.springframework.boot.security.autoconfigure.SecurityAutoConfiguration",
        "org.springframework.boot.security.autoconfigure.web.servlet.ServletWebSecurityAutoConfiguration"})
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@ConditionalOnClass({HttpSecurity.class, BearerTokenAuthenticationFilter.class})
@EnableConfigurationProperties(ModulytheSecurityProperties.class)
@EnableMethodSecurity
public class ServletSecurityAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public UserMapper userMapper() {
        return new UserMapper();
    }

    @Configuration(proxyBeanMethods = false)
    @EnableWebSecurity
    @ConditionalOnMissingBean(SecurityFilterChain.class)
    static class DefaultSecurityFilterChainConfiguration {

        @Bean
        SecurityFilterChain modulytheSecurityFilterChain(HttpSecurity http, ModulytheSecurityProperties properties,
                                                         UserMapper userMapper) {
            http.csrf(AbstractHttpConfigurer::disable)
                    .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                    .authorizeHttpRequests(requests -> requests.anyRequest().authenticated())
                    .headers(headers -> headers
                            .referrerPolicy(referrer -> referrer.policy(ReferrerPolicy.STRICT_ORIGIN_WHEN_CROSS_ORIGIN))
                            .permissionsPolicyHeader(permissions -> permissions
                                    .policy("geolocation=(), microphone=(), camera=()")));
            if (properties.mode() == ModulytheSecurityProperties.Mode.OPAQUE) {
                http.oauth2ResourceServer(oauth2 -> oauth2.opaqueToken(opaque -> opaque
                        .introspectionUri(properties.introspectionUri())
                        .introspectionClientCredentials(properties.clientId(), properties.clientSecret())
                        .authenticationConverter((token, principal) ->
                                AuthenticatedUserAuthentication.of(userMapper, principal.getAttributes(), principal))));
            } else {
                http.oauth2ResourceServer(oauth2 -> oauth2.jwt(jwt -> jwt.jwtAuthenticationConverter(
                        token -> AuthenticatedUserAuthentication.of(userMapper, token.getClaims(), token))));
            }
            return http.build();
        }
    }
}
